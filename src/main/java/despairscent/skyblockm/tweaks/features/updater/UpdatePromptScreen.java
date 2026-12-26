package despairscent.skyblockm.tweaks.features.updater;

import despairscent.skyblockm.tweaks.ModUtils;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
//? if >=26.1 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
*///?} else {
import net.minecraft.client.gui.GuiGraphics;
//?}
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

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

    private Button btnDownload;
    private Button btnOpenGitHub;
    private Button btnLater;
    private Button btnSkip;

    private Button btnRestart;
    private Button btnDone;
    private Button btnDoneLive;

    private final List<String> changelogLines = new ArrayList<>();

    public UpdatePromptScreen(Screen parent, UpdateInfo update) {
        super(Component.literal("SkyBlockM Tweaks+ Обновление"));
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

        btnDownload = this.addRenderableWidget(Button.builder(Component.literal(downloadLabel), btn -> startDownload())
                .bounds(boxLeft + 20, boxTop + boxHeight - 56, btnWidth, btnHeight)
                .build());

        btnOpenGitHub = this.addRenderableWidget(Button.builder(Component.literal("Открыть GitHub"), btn -> openGitHub())
                .bounds(boxLeft + boxWidth - 20 - btnWidth, boxTop + boxHeight - 56, btnWidth, btnHeight)
                .build());

        btnLater = this.addRenderableWidget(Button.builder(Component.literal("Позже"), btn -> this.onClose())
                .bounds(boxLeft + 20, boxTop + boxHeight - 30, btnWidth, btnHeight)
                .build());

        btnSkip = this.addRenderableWidget(Button.builder(Component.literal("Пропустить версию"), btn -> skipVersion())
                .bounds(boxLeft + boxWidth - 20 - btnWidth, boxTop + boxHeight - 30, btnWidth, btnHeight)
                .build());

        // Кнопки для состояния COMPLETED (классический перезапуск)
        btnRestart = this.addRenderableWidget(Button.builder(Component.literal("Перезапустить игру"), btn -> restartGame())
                .bounds(boxLeft + 20, boxTop + boxHeight - 38, btnWidth, btnHeight)
                .build());

        btnDone = this.addRenderableWidget(Button.builder(Component.literal("Готово (закрыть)"), btn -> this.onClose())
                .bounds(boxLeft + boxWidth - 20 - btnWidth, boxTop + boxHeight - 38, btnWidth, btnHeight)
                .build());

        // Кнопка для состояния COMPLETED при живом обновлении Hotwire (без перезапуска!)
        btnDoneLive = this.addRenderableWidget(Button.builder(Component.literal("Готово (продолжить игру)"), btn -> this.onClose())
                .bounds(boxLeft + (boxWidth - 190) / 2, boxTop + boxHeight - 38, 190, btnHeight)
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
                    if (this.minecraft != null) {
                        this.minecraft.execute(() -> {
                            this.state = State.APPLYING_HOTWIRE;
                            updateButtonVisibility();
                        });
                    }
                },
                (outcome) -> {
                    if (this.minecraft != null) {
                        this.minecraft.execute(() -> {
                            this.installOutcome = outcome;
                            this.state = State.COMPLETED;
                            updateButtonVisibility();
                        });
                    }
                },
                (error) -> {
                    if (this.minecraft != null) {
                        this.minecraft.execute(() -> {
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
            //? if >=26.3 {
            /*com.mojang.blaze3d.Blaze3D.openUri(new URI(update.htmlUrl));
            *///?} elif >=1.21.11 {
            net.minecraft.util.Util.getPlatform().openUri(new URI(update.htmlUrl));
            //?} else {
            /*net.minecraft.Util.getPlatform().openUri(new URI(update.htmlUrl));
            *///?}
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
        this.onClose();
    }

    private void restartGame() {
        if (this.minecraft != null) {
            this.minecraft.stop();
        }
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            ModUtils.setScreen(this.minecraft, parent);
        }
    }

    //? if >=26.1 {
    /*private void drawText(GuiGraphicsExtractor context, Component text, int x, int y, int color) {
        context.text(this.font, text, x, y, color, false);
    }

    private void drawCentered(GuiGraphicsExtractor context, Component text, int x, int y, int color) {
        context.centeredText(this.font, text, x, y, color);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
    *///?} else {
    private void drawText(GuiGraphics context, Component text, int x, int y, int color) {
        context.drawString(this.font, text, x, y, color, false);
    }

    private void drawCentered(GuiGraphics context, Component text, int x, int y, int color) {
        context.drawCenteredString(this.font, text, x, y, color);
    }

    @Override
    public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
    //?}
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
        drawCentered(context, Component.literal("§6§lSkyBlockM Tweaks+ " + badge), boxLeft + boxWidth / 2, boxTop + 12, 0xFFFFFFFF);

        String currentVer = UpdateChecker.getCurrentModVersion();
        String verInfo = String.format("§7Текущая: §f%s §7➔ Новая: §a%s", currentVer, update.version);
        drawCentered(context, Component.literal(verInfo), boxLeft + boxWidth / 2, boxTop + 27, 0xFFFFFFFF);

        context.fill(boxLeft + 15, boxTop + 40, boxLeft + boxWidth - 15, boxTop + 41, 0xFF444444);

        if (state == State.IDLE) {
            drawText(context, Component.literal("§eЧто нового:"), boxLeft + 20, boxTop + 47, 0xFFFFFFFF);
            int lineY = boxTop + 60;
            int maxLines = 4;
            int count = 0;
            for (String line : changelogLines) {
                if (count >= maxLines) {
                    drawText(context, Component.literal("§8...и другие изменения"), boxLeft + 20, lineY, 0xFF888888);
                    break;
                }
                String truncated = this.font.plainSubstrByWidth(line, boxWidth - 40);
                drawText(context, Component.literal("§7" + truncated), boxLeft + 20, lineY, 0xFFCCCCCC);
                lineY += 12;
                count++;
            }

            if (hotwireAvailable) {
                String hwLine = !hotwirePromptNotice.isEmpty()
                        ? "§e" + this.font.plainSubstrByWidth(hotwirePromptNotice, boxWidth - 40)
                        : "§b⚡ Hotwire активен — обновление без перезапуска и выхода";
                drawText(context, Component.literal(hwLine), boxLeft + 20, boxTop + boxHeight - 86, 0xFF55FFFF);
            }
            if (update.assetSize > 0) {
                float sizeMb = (float) update.assetSize / (1024 * 1024);
                drawText(context, Component.literal(String.format("§8Размер файла: %.1f МБ", sizeMb)), boxLeft + 20, boxTop + boxHeight - 74, 0xFF888888);
            }

        } else if (state == State.DOWNLOADING) {
            drawCentered(context, Component.literal("§eЗагрузка обновления..."), boxLeft + boxWidth / 2, boxTop + 65, 0xFFFFFFFF);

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
            drawCentered(context, Component.literal(progressText), boxLeft + boxWidth / 2, barY + 3, 0xFFFFFFFF);
            drawCentered(context, Component.literal("§7Пожалуйста, подождите..."), boxLeft + boxWidth / 2, boxTop + 110, 0xFF888888);

        } else if (state == State.APPLYING_HOTWIRE) {
            drawCentered(context, Component.literal("§b⚡ Установка через Hotwire..."), boxLeft + boxWidth / 2, boxTop + 70, 0xFF55FFFF);
            drawCentered(context, Component.literal("§fПрименяем новую версию на лету."), boxLeft + boxWidth / 2, boxTop + 92, 0xFFFFFFFF);
            drawCentered(context, Component.literal("§7Перезапуск игры и выход с сервера не требуются."), boxLeft + boxWidth / 2, boxTop + 112, 0xFFAAAAAA);

        } else if (state == State.COMPLETED) {
            if (installOutcome == ModDownloader.InstallOutcome.APPLIED_LIVE_HOTWIRE) {
                drawCentered(context, Component.literal("§a✔ Обновление применено на лету!"), boxLeft + boxWidth / 2, boxTop + 65, 0xFF55FF55);
                drawCentered(context, Component.literal("§bHotwire §fустановил и перезагрузил мод."), boxLeft + boxWidth / 2, boxTop + 87, 0xFFFFFFFF);
                drawCentered(context, Component.literal("§7Перезапуск игры и выход с сервера не требуются."), boxLeft + boxWidth / 2, boxTop + 107, 0xFFAAAAAA);
            } else if (installOutcome == ModDownloader.InstallOutcome.INSTALLED_NEXT_START) {
                drawCentered(context, Component.literal("§a✔ Обновление запланировано в Hotwire!"), boxLeft + boxWidth / 2, boxTop + 65, 0xFF55FF55);
                drawCentered(context, Component.literal("§fЭта версия требует перезапуска игры."), boxLeft + boxWidth / 2, boxTop + 87, 0xFFFFFFFF);
                drawCentered(context, Component.literal("§7Мод обновится при следующем запуске."), boxLeft + boxWidth / 2, boxTop + 107, 0xFFAAAAAA);
            } else {
                drawCentered(context, Component.literal("§a✔ Обновление успешно установлено!"), boxLeft + boxWidth / 2, boxTop + 65, 0xFF55FF55);
                drawCentered(context, Component.literal("§fНовый jar сохранён в папку mods."), boxLeft + boxWidth / 2, boxTop + 87, 0xFFFFFFFF);
                drawCentered(context, Component.literal("§7Для применения изменений перезапустите игру."), boxLeft + boxWidth / 2, boxTop + 107, 0xFFAAAAAA);
            }

        } else if (state == State.ERROR) {
            drawCentered(context, Component.literal("§c✖ Ошибка загрузки обновления"), boxLeft + boxWidth / 2, boxTop + 65, 0xFFFF5555);
            drawCentered(context, Component.literal("§7" + errorMessage), boxLeft + boxWidth / 2, boxTop + 85, 0xFFCCCCCC);
            drawCentered(context, Component.literal("§8Вы можете скачать файл вручную через кнопку «Открыть GitHub»"), boxLeft + boxWidth / 2, boxTop + 105, 0xFF888888);
        }

        //? if >=26.1 {
        /*super.extractRenderState(context, mouseX, mouseY, delta);
        *///?} else {
        super.render(context, mouseX, mouseY, delta);
        //?}
    }
}
