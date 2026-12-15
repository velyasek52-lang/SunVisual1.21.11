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
    private static volatile boolean started = false;

    public static void start() {
        if (started) return;
        started = true;
        Thread t = new Thread(() -> {
            while (true) {
                try {
                    String detected = detectWindowsMediaSong();
                    if (detected != null && !detected.isBlank()) {
                        if (!detected.equals(currentTrackTitle)) {
                            currentTrackTitle = detected;
                            currentWords = splitWords(detected);
                        }
                    } else {
                        currentTrackTitle = "";
                        currentWords = new String[0];
                    }
                    Thread.sleep(1600L);
                } catch (Throwable ignored) {
                    try { Thread.sleep(3000L); } catch (InterruptedException ignored2) {}
                }
            }
        }, "SunVisuals-SMTC-Tracker");
        t.setDaemon(true);
        t.start();
    }

    private static String[] splitWords(String title) {
        String clean = title.replaceAll("[\\[\\](){}|—–-]", " ").trim();
        String[] raw = clean.split("\\s+");
        List<String> list = new ArrayList<>();
        for (String w : raw) {
            if (!w.isBlank()) list.add(w);
        }
        return list.toArray(new String[0]);
    }

    private static String detectWindowsMediaSong() {
        String os = System.getProperty("os.name", "").toLowerCase();
        if (!os.contains("win")) return "";

        try {
            // Читаем напрямую системную медиа-сессию Windows (SMTC) — возвращает чистое "Исполнитель - Название песни"
            String psScript =
                    "[Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager, Windows.Media.Control, ContentType = WindowsRuntime] | Out-Null; " +
                    "$mgr = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]::RequestAsync().GetAwaiter().GetResult(); " +
                    "$sess = $mgr.GetCurrentSession(); " +
                    "if ($sess -ne $null) { " +
                    "  $info = $sess.GetPlaybackInfo(); " +
                    "  if ($info.PlaybackStatus -eq 'Playing') { " +
                    "    $props = $sess.TryGetMediaPropertiesAsync().GetAwaiter().GetResult(); " +
                    "    if ($props -ne $null -and $props.Title) { " +
                    "      if ($props.Artist) { Write-Output ($props.Artist + ' - ' + $props.Title) } else { Write-Output $props.Title } " +
                    "    } " +
                    "  } " +
                    "}";

            ProcessBuilder pb = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-Command", psScript);
            pb.redirectErrorStream(true);
            Process proc = pb.start();

            String result = "";
            try (BufferedReader br = new BufferedReader(new InputStreamReader(proc.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    String s = line.trim();
                    if (!s.isEmpty() && !s.startsWith("At line:") && !s.contains("Exception")) {
                        result = s;
                        break;
                    }
                }
            }
            proc.waitFor(1400L, TimeUnit.MILLISECONDS);
            if (proc.isAlive()) proc.destroyForcibly();

            if (!result.isEmpty() && result.length() <= 72) {
                return result;
            }
        } catch (Throwable ignored) {}
        return "";
    }
}
