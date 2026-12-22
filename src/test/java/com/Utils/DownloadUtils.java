package com.Utils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

/*
 * Downloaded files. Every browser saves its downloads in its own folder
 * under test-output/downloads, so a test can check exactly what it got.
 */
public class DownloadUtils {

    private static final AtomicInteger COUNTER = new AtomicInteger();

    // A new, empty folder for one browser
    public static Path newFolder() {

        Path folder = Paths.get(System.getProperty("user.dir"), "test-output", "downloads",
                System.currentTimeMillis() + "-" + COUNTER.incrementAndGet());

        try {
            Files.createDirectories(folder);
        } catch (IOException e) {
            throw new RuntimeException("Could not create the download folder " + folder, e);
        }

        return folder;
    }

    // Finished files in the folder (Chrome names unfinished ones *.crdownload)
    public static List<Path> files(Path folder) {

        try (Stream<Path> list = Files.list(folder)) {
            return list.filter(f -> !f.getFileName().toString().endsWith(".crdownload")
                            && !f.getFileName().toString().endsWith(".tmp"))
                    .sorted()
                    .toList();
        } catch (IOException e) {
            return List.of();
        }
    }

    /*
     * Waits until a new file ending with the given text (for example
     * ".pdf") is fully downloaded, and returns it, or null after the
     * given seconds. Files that were already there are ignored.
     */
    public static Path waitForNewFile(Path folder, List<Path> before, String ending, int seconds) {

        long end = System.currentTimeMillis() + seconds * 1000L;

        while (System.currentTimeMillis() < end) {

            for (Path file : files(folder)) {

                if (!before.contains(file) && file.getFileName().toString().toLowerCase().endsWith(ending.toLowerCase())) {

                    // Wait until the size stops changing
                    long size = -1;

                    while (size != size(file)) {
                        size = size(file);
                        pause(500);
                    }

                    return file;
                }
            }

            pause(500);
        }

        return null;
    }

    public static long size(Path file) {

        try {
            return Files.size(file);
        } catch (IOException e) {
            return -1;
        }
    }

    // True when the file really is a PDF (it starts with "%PDF-")
    public static boolean isPdf(Path file) {

        return startsWith(file, "%PDF-");
    }

    public static boolean startsWith(Path file, String text) {

        try {
            byte[] start = Files.readAllBytes(file);
            String head = new String(start, 0, Math.min(start.length, 64), StandardCharsets.UTF_8);
            return head.replace("\uFEFF", "").startsWith(text);
        } catch (IOException e) {
            return false;
        }
    }

    public static String read(Path file) {

        try {
            return Files.readString(file, StandardCharsets.UTF_8).replace("\uFEFF", "");
        } catch (IOException e) {
            return "";
        }
    }

    private static void pause(int millis) {

        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
