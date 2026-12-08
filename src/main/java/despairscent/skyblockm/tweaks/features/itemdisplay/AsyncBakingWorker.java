package despairscent.skyblockm.tweaks.features.itemdisplay;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Single low-priority background daemon worker for ItemDisplay baking.
 * Designed specifically for weak 2-4 core CPUs:
 * - Only 1 worker thread at MIN_PRIORITY + 1 so it never starves the Render Thread or ChunkBuilder.
 * - Lock-free coalescing queue per entityId: rapid updates to the same entity collapse into 1 task.
 * - Generation counter + RW lock for safe, instant cancellation on world clear / resource reload.
 */
public final class AsyncBakingWorker<S, R> {
    private final ConcurrentHashMap<Integer, S> latestSnapshots = new ConcurrentHashMap<>();
    private final LinkedBlockingQueue<Integer> pendingIds = new LinkedBlockingQueue<>();
    private final ConcurrentLinkedQueue<R> completedResults = new ConcurrentLinkedQueue<>();
    private final AtomicLong generation = new AtomicLong(0L);
    private final ReentrantReadWriteLock reloadLock = new ReentrantReadWriteLock();
    private final Function<S, R> processor;
    private final Thread workerThread;

    public AsyncBakingWorker(String threadName, Function<S, R> processor) {
        this.processor = processor;
        this.workerThread = new Thread(this::runLoop, threadName);
        this.workerThread.setDaemon(true);
        this.workerThread.setPriority(Math.min(Thread.NORM_PRIORITY, Thread.MIN_PRIORITY + 1));
        this.workerThread.start();
    }

    public long getGeneration() {
        return generation.get();
    }

    public void enqueue(int entityId, S snapshot) {
        S prev = latestSnapshots.put(entityId, snapshot);
        if (prev == null) {
            pendingIds.offer(entityId);
        }
    }

    public void cancel(int entityId) {
        latestSnapshots.remove(entityId);
    }

    public boolean isQueued(int entityId) {
        return latestSnapshots.containsKey(entityId);
    }

    public boolean hasPendingWork() {
        return !latestSnapshots.isEmpty() || !pendingIds.isEmpty();
    }

    public int drainCompleted(long maxNanosBudget, Consumer<R> consumer) {
        if (completedResults.isEmpty()) return 0;
        long deadline = System.nanoTime() + maxNanosBudget;
        int count = 0;
        R result;
        while ((result = completedResults.poll()) != null) {
            consumer.accept(result);
            count++;
            // Check time budget every 8 items to amortize System.nanoTime() overhead
            if ((count & 7) == 0 && System.nanoTime() >= deadline) {
                break;
            }
        }
        return count;
    }

    public long resetGeneration() {
        reloadLock.writeLock().lock();
        try {
            long newGen = generation.incrementAndGet();
            latestSnapshots.clear();
            pendingIds.clear();
            completedResults.clear();
            return newGen;
        } finally {
            reloadLock.writeLock().unlock();
        }
    }

    private void runLoop() {
        while (!Thread.currentThread().isInterrupted()) {
            try {
                Integer entityId = pendingIds.take();
                S snapshot = latestSnapshots.remove(entityId);
                if (snapshot == null) {
                    continue;
                }
                R result = null;
                reloadLock.readLock().lock();
                try {
                    result = processor.apply(snapshot);
                } catch (Throwable ignored) {
                    // Protect worker loop from any unexpected modded model exception
                } finally {
                    reloadLock.readLock().unlock();
                }
                if (result != null) {
                    completedResults.offer(result);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Throwable ignored) {
                // Keep daemon alive
            }
        }
    }
}
