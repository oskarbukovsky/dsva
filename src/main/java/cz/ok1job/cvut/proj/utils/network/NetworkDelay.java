package cz.ok1job.cvut.proj.utils.network;

import java.io.IOException;
import java.util.concurrent.ThreadLocalRandom;

public final class NetworkDelay {
    private static volatile int minimumMillis;
    private static volatile int maximumMillis;

    public static synchronized void setRange(int minimumMillis, int maximumMillis) {
        if (minimumMillis < 0 || maximumMillis < minimumMillis) {
            throw new IllegalArgumentException("Invalid network delay range");
        }
        NetworkDelay.minimumMillis = minimumMillis;
        NetworkDelay.maximumMillis = maximumMillis;
    }

    public static void setMinimumMillis(int minimumMillis) {
        setRange(minimumMillis, Math.max(minimumMillis, maximumMillis));
    }

    public static void setMaximumMillis(int maximumMillis) {
        setRange(Math.min(minimumMillis, maximumMillis), maximumMillis);
    }

    static void await() throws IOException {
        int minimum = minimumMillis;
        int maximum = maximumMillis;
        if (maximum == 0) {
            return;
        }

        int delay = ThreadLocalRandom.current().nextInt(minimum, maximum + 1);
        try {
            Thread.sleep(delay);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted during simulated network delay", exception);
        }
    }

    private NetworkDelay() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }
}