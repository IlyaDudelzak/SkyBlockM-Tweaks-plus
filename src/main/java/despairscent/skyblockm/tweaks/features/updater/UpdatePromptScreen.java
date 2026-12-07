package despairscent.skyblockm.tweaks.features.updater;

import despairscent.skyblockm.tweaks.ModUtils;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

public class UpdatePromptScreen extends Screen {

    private enum State {
        IDLE,
        DOWNLOADING,
        APPLYING_HOTWIRE,
        COMPLETED,
        ERROR
    }

    private final Screen parent;
    private final UpdateInfo update;
    private final boolean hotwireAvailable;

    private State state = State.IDLE;
    private ModDownloader.InstallOutcome installOutcome = ModDownloader.InstallOutcome.INSTALLED_RESTART_REQUIRED;
    private float downloadProgress = 0.0f;
    private long downloadedBytes = 0;
    private long totalBytes = 0;
    private String errorMessage = "";
    private String hotwirePromptNotice = "";

    private ButtonWidget btnDownload;
    private ButtonWidget btnOpenGitHub;
    private ButtonWidget btnLater;
    private ButtonWidget btnSkip;

    private ButtonWidget btnRestart;
    private ButtonWidget btnDone;
    private ButtonWidget btnDoneLive;

    private final List<String> changelogLines = new ArrayList<>();

    public UpdatePromptScreen(Screen parent, UpdateInfo update) {
        super(Text.literal("SkyBlockM Tweaks+ Обновление"));
        this.parent = parent;
        this.update = update;
        this.hotwireAvailable = HotwireCompat.isAvailable();
        this.totalBytes = update.assetSize;

        if (update.body != null && !update.body.isEmpty()) {
            String[] lines = update.body.split("\n");
            for (String line : lines) {
                String cleaned = cleanMarkdown(line);
                if (!cleaned.isEmpty()) {
                    changelogLines.add(cleaned);
                }
            }
        }
    }

    private static String cleanMarkdown(String line) {
        if (line == null) return "";
        String s = line.trim();
        s = s.replaceAll("^(?:>\\s*)+", "");
        s = s.replaceAll("^#+\\s*", "");
        s = s.replaceAll("\\[([^\\]]+)\\]\\([^)]+\\)", "$1");
        s = s.replace("`", "");
        s = s.replace("**", "");
        s = s.replace("__", "");
        s = s.replace("~~", "");
        return s.trim();
    }

    @Override
    protected void init() {
        super.init();

        int boxWidth = 340;
        int boxHeight = 228;
        int boxLeft = (this.width - boxWidth) / 2;
        int boxTop = (this.height - boxHeight) / 2;

        int btnWidth = 145;
        int btnHeight = 20;

        String downloadLabel = hotwireAvailable ? "Обновить без перезапуска" : "Скачать и установить";

        btnDownload = this.addDrawableChild(ButtonWidget.builder(Text.literal(downloadLabel), btn -> startDownload())
                .dimensions(boxLeft + 20, boxTop + boxHeight - 56, btnWidth, btnHeight)
                .build());

        btnOpenGitHub = this.addDrawableChild(ButtonWidget.builder(Text.literal("Открыть GitHub"), btn -> openGitHub())
                .dimensions(boxLeft + boxWidth - 20 - btnWidth, boxTop + boxHeight - 56, btnWidth, btnHeight)
                .build());

        btnLater = this.addDrawableChild(ButtonWidget.builder(Text.literal("Позже"), btn -> this.close())
                .dimensions(boxLeft + 20, boxTop + boxHeight - 30, btnWidth, btnHeight)
                .build());

        btnSkip = this.addDrawableChild(ButtonWidget.builder(Text.literal("Пропустить версию"), btn -> skipVersion())
                .dimensions(boxLeft + boxWidth - 20 - btnWidth, boxTop + boxHeight - 30, btnWidth, btnHeight)
                .build());

        // Кнопки для состояния COMPLETED (классический перезапуск)
        btnRestart = this.addDrawableChild(ButtonWidget.builder(Text.literal("Перезапустить игру"), btn -> restartGame())
                .dimensions(boxLeft + 20, boxTop + boxHeight - 38, btnWidth, btnHeight)
                .build());

        btnDone = this.addDrawableChild(ButtonWidget.builder(Text.literal("Готово (закрыть)"), btn -> this.close())
                .dimensions(boxLeft + boxWidth - 20 - btnWidth, boxTop + boxHeight - 38, btnWidth, btnHeight)
                .build());

        // Кнопка для состояния COMPLETED при живом обновлении Hotwire (без перезапуска!)
        btnDoneLive = this.addDrawableChild(ButtonWidget.builder(Text.literal("Готово (продолжить игру)"), btn -> this.close())
                .dimensions(boxLeft + (boxWidth - 190) / 2, boxTop + boxHeight - 38, 190, btnHeight)
                .build());

        updateButtonVisibility();
    }

    private void updateButtonVisibility() {
        boolean idleOrBusy = (state == State.IDLE || state == State.DOWNLOADING || state == State.APPLYING_HOTWIRE);
        btnDownload.visible = idleOrBusy;
        btnOpenGitHub.visible = idleOrBusy;
        btnLater.visible = idleOrBusy;
        btnSkip.visible = idleOrBusy;

        boolean isCompleted = (state == State.COMPLETED);
        boolean appliedLive = isCompleted && (installOutcome == ModDownloader.InstallOutcome.APPLIED_LIVE_HOTWIRE);
        btnRestart.visible = isCompleted && !appliedLive;
        btnDone.visible = isCompleted && !appliedLive;
        btnDoneLive.visible = appliedLive;

        if (state == State.DOWNLOADING || state == State.APPLYING_HOTWIRE) {
            btnDownload.active = false;
            btnLater.active = false;
            btnSkip.active = false;
        } else if (state == State.IDLE) {
            btnDownload.active = true;
            btnLater.active = true;
            btnSkip.active = true;
        } else if (state == State.ERROR) {
            btnDownload.visible = true;
            btnDownload.active = true;
            btnOpenGitHub.visible = true;
            btnLater.visible = true;
            btnLater.active = true;
        }
    }

    private void startDownload() {
        if (hotwireAvailable && HotwireCompat.needsOpeningPrompt()) {
            if (HotwireCompat.showOpeningPrompt()) {
                this.hotwirePromptNotice = "Примите окно Hotwire, затем нажмите «Обновить без перезапуска» ещё раз";
                return;
            }
        }
        this.hotwirePromptNotice = "";
        state = State.DOWNLOADING;
        updateButtonVisibility();

        ModDownloader.downloadAndInstall(update,
                (percent, downloaded, total) -> {
                    this.downloadProgress = percent;
                    this.downloadedBytes = downloaded;
                    this.totalBytes = total;
                },
                () -> {
                    if (this.client != null) {
                        this.client.execute(() -> {
                            this.state = State.APPLYING_HOTWIRE;
                            updateButtonVisibility();
                        });
                    }
                },
                (outcome) -> {
                    if (this.client != null) {
                        this.client.execute(() -> {
                            this.installOutcome = outcome;
                            this.state = State.COMPLETED;
                            updateButtonVisibility();
                        });
                    }
                },
                (error) -> {
                    if (this.client != null) {
                        this.client.execute(() -> {
                            this.state = State.ERROR;
                            this.errorMessage = error;
                            updateButtonVisibility();
                        });
                    }
                }
        );
    }

    private void openGitHub() {
        try {
            net.minecraft.util.Util.getOperatingSystem().open(new URI(update.htmlUrl));
        } catch (Throwable t) {
            try {
                if (java.awt.Desktop.isDesktopSupported()) {
                    java.awt.Desktop.getDesktop().browse(new URI(update.htmlUrl));
                }
            } catch (Throwable ignored) {}
        }
    }

    private void skipVersion() {
        if (ModUtils.CONFIG != null && ModUtils.CONFIG.updater != null) {
            ModUtils.CONFIG.updater.ignoredVersion = update.version;
            ModUtils.CONFIG.save();
        }
        this.close();
    }

    private void restartGame() {
        if (this.client != null) {
            this.client.scheduleStop();
        }
    }

    @Override
    public void close() {
        if (this.client != null) {
            this.client.setScreen(parent);
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, this.width, this.height, 0xC0101010);

        int boxWidth = 340;
        int boxHeight = 228;
        int boxLeft = (this.width - boxWidth) / 2;
        int boxTop = (this.height - boxHeight) / 2;

        context.fill(boxLeft, boxTop, boxLeft + boxWidth, boxTop + boxHeight, 0xEE1E1E1E);

        int borderColor = hotwireAvailable ? 0xFF55FFFF : (update.isNightly ? 0xFFFFAA00 : 0xFF55FF55);
        context.fill(boxLeft, boxTop, boxLeft + boxWidth, boxTop + 1, borderColor);
        context.fill(boxLeft, boxTop + boxHeight - 1, boxLeft + boxWidth, boxTop + boxHeight, borderColor);
        context.fill(boxLeft, boxTop, boxLeft + 1, boxTop + boxHeight, borderColor);
        context.fill(boxLeft + boxWidth - 1, boxTop, boxLeft + boxWidth, boxTop + boxHeight, borderColor);

        String badge = update.isNightly ? "§e[Dev / Nightly]" : "§a[Релиз]";
        context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("§6§lSkyBlockM Tweaks+ " + badge), boxLeft + boxWidth / 2, boxTop + 12, 0xFFFFFFFF);

        String currentVer = UpdateChecker.getCurrentModVersion();
        String verInfo = String.format("§7Текущая: §f%s §7➔ Новая: §a%s", currentVer, update.version);
        context.drawCenteredTextWithShadow(this.textRenderer, Text.literal(verInfo), boxLeft + boxWidth / 2, boxTop + 27, 0xFFFFFFFF);

        context.fill(boxLeft + 15, boxTop + 40, boxLeft + boxWidth - 15, boxTop + 41, 0xFF444444);

        if (state == State.IDLE) {
            context.drawText(this.textRenderer, Text.literal("§eЧто нового:"), boxLeft + 20, boxTop + 47, 0xFFFFFFFF, false);
            int lineY = boxTop + 60;
            int maxLines = 4;
            int count = 0;
            for (String line : changelogLines) {
                if (count >= maxLines) {
                    context.drawText(this.textRenderer, Text.literal("§8...и другие изменения"), boxLeft + 20, lineY, 0xFF888888, false);
                    break;
                }
                String truncated = this.textRenderer.trimToWidth(line, boxWidth - 40);
                context.drawText(this.textRenderer, Text.literal("§7" + truncated), boxLeft + 20, lineY, 0xFFCCCCCC, false);
                lineY += 12;
                count++;
            }

            if (hotwireAvailable) {
                String hwLine = !hotwirePromptNotice.isEmpty()
                        ? "§e" + this.textRenderer.trimToWidth(hotwirePromptNotice, boxWidth - 40)
                        : "§b⚡ Hotwire активен — обновление без перезапуска и выхода";
                context.drawText(this.textRenderer, Text.literal(hwLine), boxLeft + 20, boxTop + boxHeight - 86, 0xFF55FFFF, false);
            }
            if (update.assetSize > 0) {
                float sizeMb = (float) update.assetSize / (1024 * 1024);
                context.drawText(this.textRenderer, Text.literal(String.format("§8Размер файла: %.1f МБ", sizeMb)), boxLeft + 20, boxTop + boxHeight - 74, 0xFF888888, false);
            }

        } else if (state == State.DOWNLOADING) {
            context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("§eЗагрузка обновления..."), boxLeft + boxWidth / 2, boxTop + 65, 0xFFFFFFFF);

            int barX = boxLeft + 20;
            int barY = boxTop + 85;
            int barW = boxWidth - 40;
            int barH = 14;

            context.fill(barX, barY, barX + barW, barY + barH, 0xFF333333);
            int filled = (int) (barW * Math.min(1.0f, Math.max(0.0f, downloadProgress)));
            context.fill(barX, barY, barX + filled, barY + barH, 0xFF55FF55);

            String progressText = String.format("%.0f%% (%.1f / %.1f МБ)",
                    downloadProgress * 100,
                    (float) downloadedBytes / (1024 * 1024),
                    (float) totalBytes / (1024 * 1024));
            context.drawCenteredTextWithShadow(this.textRenderer, Text.literal(progressText), boxLeft + boxWidth / 2, barY + 3, 0xFFFFFFFF);
            context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("§7Пожалуйста, подождите..."), boxLeft + boxWidth / 2, boxTop + 110, 0xFF888888);

        } else if (state == State.APPLYING_HOTWIRE) {
            context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("§b⚡ Установка через Hotwire..."), boxLeft + boxWidth / 2, boxTop + 70, 0xFF55FFFF);
            context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("§fПрименяем новую версию на лету."), boxLeft + boxWidth / 2, boxTop + 92, 0xFFFFFFFF);
            context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("§7Перезапуск игры и выход с сервера не требуются."), boxLeft + boxWidth / 2, boxTop + 112, 0xFFAAAAAA);

        } else if (state == State.COMPLETED) {
            if (installOutcome == ModDownloader.InstallOutcome.APPLIED_LIVE_HOTWIRE) {
                context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("§a✔ Обновление применено на лету!"), boxLeft + boxWidth / 2, boxTop + 65, 0xFF55FF55);
                context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("§bHotwire §fустановил и перезагрузил мод."), boxLeft + boxWidth / 2, boxTop + 87, 0xFFFFFFFF);
                context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("§7Перезапуск игры и выход с сервера не требуются."), boxLeft + boxWidth / 2, boxTop + 107, 0xFFAAAAAA);
            } else if (installOutcome == ModDownloader.InstallOutcome.INSTALLED_NEXT_START) {
                context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("§a✔ Обновление запланировано в Hotwire!"), boxLeft + boxWidth / 2, boxTop + 65, 0xFF55FF55);
                context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("§fЭта версия требует перезапуска игры."), boxLeft + boxWidth / 2, boxTop + 87, 0xFFFFFFFF);
                context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("§7Мод обновится при следующем запуске."), boxLeft + boxWidth / 2, boxTop + 107, 0xFFAAAAAA);
            } else {
                context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("§a✔ Обновление успешно установлено!"), boxLeft + boxWidth / 2, boxTop + 65, 0xFF55FF55);
                context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("§fНовый jar сохранён в папку mods."), boxLeft + boxWidth / 2, boxTop + 87, 0xFFFFFFFF);
                context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("§7Для применения изменений перезапустите игру."), boxLeft + boxWidth / 2, boxTop + 107, 0xFFAAAAAA);
            }

        } else if (state == State.ERROR) {
            context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("§c✖ Ошибка загрузки обновления"), boxLeft + boxWidth / 2, boxTop + 65, 0xFFFF5555);
            context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("§7" + errorMessage), boxLeft + boxWidth / 2, boxTop + 85, 0xFFCCCCCC);
            context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("§8Вы можете скачать файл вручную через кнопку «Открыть GitHub»"), boxLeft + boxWidth / 2, boxTop + 105, 0xFF888888);
        }

        super.render(context, mouseX, mouseY, delta);
    }
}
