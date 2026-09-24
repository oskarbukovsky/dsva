package cz.ok1job.cvut.dsva.utils;

import java.security.SecureRandom;
import java.util.Objects;

public final class WorkerId {
    private static final String CHARS = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";

    private static final SecureRandom RANDOM = new SecureRandom();
    private final String value;

    private WorkerId(String value) {
        Objects.requireNonNull(value, "value");
        if (value.length() != 4 || value.chars().anyMatch(character -> CHARS.indexOf(character) < 0)) {
            throw new IllegalArgumentException("Worker ID must contain exactly 4 alphanumeric characters");
        }
        this.value = value;
    }

    public static WorkerId generate() {
        StringBuilder id = new StringBuilder(4);

        for (int i = 0; i < 4; i++) {
            id.append(CHARS.charAt(RANDOM.nextInt(CHARS.length())));
        }

        return new WorkerId(id.toString());
    }

    public String value() {
        return value;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof WorkerId workerId)) {
            return false;
        }
        return value.equals(workerId.value);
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