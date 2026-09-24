package cz.ok1job.cvut.dsva.utils;

import java.util.function.IntFunction;

public final class BitField<T> {
    private final int offset;
    @SuppressWarnings("unused")
    private final int bits;
    private final int mask;
    private final IntFunction<T> decoder;
    private final java.util.function.ToIntFunction<T> encoder;

    public BitField(
            int offset,
            int bits,
            IntFunction<T> decoder,
            java.util.function.ToIntFunction<T> encoder) {
        this.offset = offset;
        this.bits = bits;
        this.mask = (1 << bits) - 1;
        this.decoder = decoder;
        this.encoder = encoder;
    }

    public void set(byte[] data, T value) {
        int current = data[0] & 0xFF;

        current &= ~(mask << offset);
        current |= (encoder.applyAsInt(value) & mask) << offset;

        data[0] = (byte) current;
    }

    public T get(byte[] data) {
        int value = ((data[0] & 0xFF) >> offset) & mask;
        return decoder.apply(value);
    }
}