package com.sunvisuals;

import com.sunvisuals.core.VisualConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class SunMediaTracker {

    private static volatile String currentTitle = "SunVisuals Ambient";
    private static volatile String currentArtist = "No Media Playing";
    private static volatile boolean isPlaying = false;
    private static volatile String currentLyricLine = "♪ SunVisuals 1.21.11 ♪";

    private static float islandExpandAnim = 0.0f;
    private static long lastFrameNs = System.nanoTime();
    private static boolean trackerStarted = false;

    public static void init() {
        if (trackerStarted) return;
        trackerStarted = true;

        ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "SunVisuals-MediaTracker");
            t.setDaemon(true);
            return t;
        });

        // Каждые 2 секунды опрашиваем системный медиа-плеер Windows (Spotify, Яндекс Музыка, браузер и т.д.)
        executor.scheduleAtFixedRate(SunMediaTracker::pollSystemMedia, 1, 2, TimeUnit.SECONDS);
    }

    private static void pollSystemMedia() {
        try {
            String os = System.getProperty("os.name", "").toLowerCase();
            if (!os.contains("win")) return;

            String psCommand =
                    "Add-Type -AssemblyName System.Runtime.WindowsRuntime; " +
                    "$mgr = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager,Windows.Media.Control,ContentType=WindowsRuntime]::RequestAsync().GetAwaiter().GetResult(); " +
                    "$session = $mgr.GetCurrentSession(); " +
                    "if ($session -ne $null) { " +
                    "  $info = $session.TryGetMediaPropertiesAsync().GetAwaiter().GetResult(); " +
                    "  $pb = $session.GetPlaybackInfo(); " +
                    "  Write-Output ($pb.PlaybackStatus.ToString() + '|' + $info.Title + '|' + $info.Artist); " +
                    "}";

            ProcessBuilder pb = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-Command", psCommand);
            pb.redirectErrorStream(true);
            Process process = pb.start();

            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line = reader.readLine();
                if (line != null && line.contains("|")) {
                    String[] parts = line.split("\\|", 3);
                    if (parts.length >= 3) {
                        isPlaying = "Playing".equalsIgnoreCase(parts[0].trim());
                        String title = parts[1].trim();
                        String artist = parts[2].trim();
                        if (!title.isEmpty()) {
                            currentTitle = title;
                            currentArtist = artist.isEmpty() ? "Unknown Artist" : artist;
                            currentLyricLine = "♪ " + currentArtist + " — " + currentTitle + " ♪";
                        }
                    }
                } else {
                    isPlaying = false;
                }
            }
            process.waitFor(1500, TimeUnit.MILLISECONDS);
        } catch (Throwable ignored) {
        }
    }

    /**
     * Рендер Dynamic Island («Сейчас играет») в верхней части экрана (вызывать в InGameHudMixin).
     */
    public static void renderDynamicIsland(DrawContext ctx, MinecraftClient client) {
        if (!VisualConfig.INSTANCE.dynamicIslandEnabled || client == null || client.textRenderer == null) return;

        long now = System.nanoTime();
        float dt = MathHelper.clamp((now - lastFrameNs) / 1_000_000_000.0f, 0.0f, 0.1f);
        lastFrameNs = now;

        float targetExpand = isPlaying ? 1.0f : 0.0f;
        islandExpandAnim = MathHelper.lerp(MathHelper.clamp(dt * 8.0f, 0.0f, 1.0f), islandExpandAnim, targetExpand);

        int screenW = ctx.getScaledWindowWidth();
        String displayTitle = isPlaying ? currentTitle : "Сейчас ничего не играет";
        String displayArtist = isPlaying ? currentArtist : "SunVisuals Media";

        int textW = Math.max(SunFont.getWidth(client, displayTitle), SunFont.getWidth(client, displayArtist));
        int baseWidth = MathHelper.clamp(textW + 58, 130, 260);
        int width = (int) MathHelper.lerp(islandExpandAnim, 125, baseWidth);
        int height = (int) MathHelper.lerp(islandExpandAnim, 22, 32);

        int x = (screenW - width) / 2;
        int y = 6;

        // Тёмная капсула Dynamic Island с солнечной обводкой
        int bgCol = 0xE60B0D12;
        int borderCol = isPlaying ? VisualConfig.INSTANCE.accentColor : 0x55FFFFFF;

        fillRoundedBox(ctx, x, y, width, height, bgCol);
        drawBorderBox(ctx, x, y, width, height, borderCol);

        // Слева — пульсирующий эквалайзер (5 полосок)
        float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;
        int eqX = x + 10;
        int eqCenterY = y + height / 2;
        for (int i = 0; i < 5; i++) {
            float wave = isPlaying
                    ? (0.35f + 0.65f * Math.abs(MathHelper.sin(time * 7.5f + i * 1.3f)))
                    : 0.2f;
            int barH = Math.max(3, (int) (wave * (height - 10)));
            int barCol = (i % 2 == 0) ? VisualConfig.INSTANCE.accentColor : 0xFFFFD54F;
            ctx.fill(eqX + i * 4, eqCenterY - barH / 2, eqX + i * 4 + 2, eqCenterY + barH / 2, barCol);
        }

        // Текст трека и исполнителя
        int textX = eqX + 26;
        if (islandExpandAnim > 0.3f) {
            SunFont.drawText(ctx, client, trimText(client, displayTitle, width - 44), textX, y + 6, 0xFFFFFFFF);
            SunFont.drawScaledText(ctx, client, trimText(client, displayArtist, width - 44), textX, y + 18, 0.85f, 0xFFB0B8C8, false);
        } else {
            SunFont.drawText(ctx, client, "Нет трека", textX, y + 7, 0xFF9AA3B2);
        }
    }

    /**
     * Рендер World Lyrics (3D-текст трека в мире над/перед игроком).
     */
    public static void renderWorldLyrics(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d cameraPos) {
        if (!VisualConfig.INSTANCE.worldLyricsEnabled) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.player == null || client.textRenderer == null) return;

        float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;
        float floatY = MathHelper.sin(time * 2.2f) * 0.08f;

        // Позиция текста: на 2.45 блока выше ног игрока (над головой / нимбом)
        double wx = MathHelper.lerp(client.getRenderTickCounter().getTickProgress(true), client.player.prevX, client.player.getX());
        double wy = MathHelper.lerp(client.getRenderTickCounter().getTickProgress(true), client.player.prevY, client.player.getY()) + 2.48 + floatY;
        double wz = MathHelper.lerp(client.getRenderTickCounter().getTickProgress(true), client.player.prevZ, client.player.getZ());

        matrices.push();
        matrices.translate(wx - cameraPos.x, wy - cameraPos.y, wz - cameraPos.z);

        // Поворачиваем текст строго лицом к камере (Billboard)
        matrices.multiply(client.gameRenderer.getCamera().getRotation());
        float baseScale = 0.024f * VisualConfig.INSTANCE.lyricsScale;
        matrices.scale(baseScale, -baseScale, baseScale);

        Text lyricText = SunFont.styled(currentLyricLine);
        int textWidth = client.textRenderer.getWidth(lyricText);
        float drawX = -textWidth / 2.0f;

        Matrix4f mat = matrices.peek().getPositionMatrix();
        client.textRenderer.draw(
                lyricText,
                drawX,
                0.0f,
                0xFFFFE082,
                true,
                mat,
                consumers,
                TextRenderer.TextLayerType.SEE_THROUGH,
                0x66000000,
                0xF000F0
        );

        matrices.pop();
    }

    private static String trimText(MinecraftClient client, String text, int maxWidth) {
        if (SunFont.getWidth(client, text) <= maxWidth) return text;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            if (SunFont.getWidth(client, sb.toString() + "...") >= maxWidth) break;
            sb.append(text.charAt(i));
        }
        return sb + "...";
    }

    private static void fillRoundedBox(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x + 2, y, x + w - 2, y + h, color);
        ctx.fill(x, y + 2, x + 2, y + h - 2, color);
        ctx.fill(x + w - 2, y + 2, x + w, y + h - 2, color);
    }

    private static void drawBorderBox(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x + 2, y, x + w - 2, y + 1, color);
        ctx.fill(x + 2, y + h - 1, x + w - 2, y + h, color);
        ctx.fill(x, y + 2, x + 1, y + h - 2, color);
        ctx.fill(x + w - 1, y + 2, x + w, y + h - 2, color);
    }
}
