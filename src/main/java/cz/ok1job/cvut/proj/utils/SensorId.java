package cz.ok1job.cvut.proj.utils;

import java.security.SecureRandom;
import java.util.Objects;

public final class SensorId {
    private static final String CHARS = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";

    private static final SecureRandom RANDOM = new SecureRandom();
    private final String value;

    private SensorId(String value) {
        Objects.requireNonNull(value, "value");
        if (value.length() != 4 || value.chars().anyMatch(character -> CHARS.indexOf(character) < 0)) {
            throw new IllegalArgumentException("Worker ID must contain exactly 4 alphanumeric characters");
        }
        this.value = value;
    }

    public static SensorId generate() {
        StringBuilder id = new StringBuilder(4);

        for (int i = 0; i < 4; i++) {
            id.append(CHARS.charAt(RANDOM.nextInt(CHARS.length())));
        }

        return new SensorId(id.toString());
    }

    public String value() {
        return value;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof SensorId SensorId)) {
            return false;
        }
        return value.equals(SensorId.value);
    }

    @Override
    public int hashCode() {
        return value.hashCode();
    }

    @Override
    public String toString() {
        return value;
    }
}
