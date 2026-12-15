package com.sunvisuals;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class SunMediaTracker {

    public static volatile String currentTrackTitle = "";
    public static volatile String[] currentWords = new String[0];
    public static volatile long trackUpdateTime = 0L;
    private static volatile boolean started = false;

    public static void start() {
        if (started) return;
        started = true;
        Thread t = new Thread(() -> {
            while (true) {
                try {
                    String detected = detectBrowserMusicTitle();
                    if (detected != null && !detected.isBlank()) {
                        if (!detected.equals(currentTrackTitle)) {
                            currentTrackTitle = detected;
                            currentWords = splitIntoLyricsWords(detected);
                            trackUpdateTime = System.currentTimeMillis();
                        }
                    } else {
                        currentTrackTitle = "";
                        currentWords = new String[0];
                    }
                    Thread.sleep(1800L);
                } catch (Throwable ignored) {
                    try { Thread.sleep(3000L); } catch (InterruptedException ignored2) {}
                }
            }
        }, "SunVisuals-MediaTracker");
        t.setDaemon(true);
        t.start();
    }

    private static String[] splitIntoLyricsWords(String title) {
        String clean = title.replaceAll("[\\[\\](){}|—–-]", " ").trim();
        String[] raw = clean.split("\\s+");
        List<String> list = new ArrayList<>();
        for (String w : raw) {
            if (!w.isBlank()) list.add(w);
        }
        return list.toArray(new String[0]);
    }

    private static String detectBrowserMusicTitle() {
        String os = System.getProperty("os.name", "").toLowerCase();
        if (!os.contains("win")) return "";

        try {
            // Быстрый опрос заголовков окон браузеров и плееров Windows (нагрузка на FPS = 0%)
            String cmd = "Get-Process | Where-Object { $_.MainWindowTitle -ne '' -and ($_.ProcessName -match 'chrome|msedge|opera|yandex|firefox|brave|spotify') } | Select-Object -ExpandProperty MainWindowTitle";
            ProcessBuilder pb = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-Command", cmd);
            pb.redirectErrorStream(true);
            Process proc = pb.start();

            List<String> titles = new ArrayList<>();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(proc.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    String s = line.trim();
                    if (!s.isEmpty()) titles.add(s);
                }
            }
            proc.waitFor(1200L, TimeUnit.MILLISECONDS);
            if (proc.isAlive()) proc.destroyForcibly();

            for (String raw : titles) {
                String lower = raw.toLowerCase();
                // Фильтруем только вкладки с музыкой / видео / плеерами, игнорируем обычные страницы и GitHub
                if (lower.contains("github") || lower.contains("новая вкладка") || lower.contains("new tab") || lower.contains("настройки")) {
                    continue;
                }
                if (lower.contains("youtube") || lower.contains("яндекс музыка") || lower.contains("yandex music")
                        || lower.contains("vk музыка") || lower.contains("вконтакте") || lower.contains("soundcloud")
                        || lower.contains("spotify") || lower.contains("music") || lower.contains("музыка")
                        || lower.contains("remix") || lower.contains("bassboost") || lower.contains("bass")
                        || raw.contains(" - ") || raw.contains(" — ")) {

                    String cleaned = raw
                            .replace(" - YouTube Music", "")
                            .replace(" - YouTube", "")
                            .replace(" — Яндекс Музыка", "")
                            .replace(" - Яндекс Музыка", "")
                            .replace(" | ВКонтакте", "")
                            .replace(" - Google Chrome", "")
                            .replace(" - Microsoft Edge", "")
                            .replace(" - Yandex Browser", "")
                            .replace(" - Opera", "")
                            .trim();
                    if (!cleaned.isEmpty() && cleaned.length() <= 64) {
                        return cleaned;
                    }
                }
            }
        } catch (Throwable ignored) {}
        return "";
    }
}
