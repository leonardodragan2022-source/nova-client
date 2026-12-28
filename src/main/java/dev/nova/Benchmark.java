package dev.nova;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.util.Arrays;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Records real frame times for 60 seconds. */
final class Benchmark {
    private long[] times;
    private int count;
    private long start, last;

    void begin() {
        times = new long[200_000];
        count = 0;
        start = last = System.nanoTime();
    }

    void frame(Minecraft mc) {
        if (times == null) return;
        long now = System.nanoTime();
        if (count < times.length) times[count++] = now - last;
        last = now;
        if (now - start < 60_000_000_000L) return;

        long[] sorted = Arrays.copyOf(times, count);
        times = null;
        Arrays.sort(sorted);
        double average = count * 1e9 / (now - start);
        // "1% low": FPS equivalent of the average of the slowest 1% of frames
        int n = Math.max(1, sorted.length / 100);
        double low = 1e9 / Arrays.stream(sorted, sorted.length - n, sorted.length).average().orElse(1);
        String result = String.format("average %.1f FPS, 1%% low %.1f FPS", average, low);
        if (mc.player != null) mc.player.displayClientMessage(Component.literal("[Watch?] " + result), false);
        try {
            Path file = FabricLoader.getInstance().getConfigDir().resolve("nova-benchmarks.txt");
            Files.writeString(file, LocalDateTime.now() + " " + result + "\n",
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            System.err.println("[NOVA] Could not save benchmark: " + e);
        }
    }
}
