package ru.yandex.practicum.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CodecTest {
    @Test
    void usesUrlAlphabetWithoutPadding() {
        byte[] bytes = new byte[32];
        bytes[0] = (byte) 0xfb;
        bytes[1] = (byte) 0xff;
        String signature = Codec.encode(bytes);
        assertEquals("-_8" + "A".repeat(40), signature);
        assertArrayEquals(bytes, Codec.decode(signature));
    }

    @Test
    void rejectsMalformedSignatures() {
        String prefix = "A".repeat(42);
        assertThrows(IllegalArgumentException.class, () -> Codec.decode(null));
        assertThrows(IllegalArgumentException.class, () -> Codec.decode(prefix));
        assertThrows(IllegalArgumentException.class, () -> Codec.decode(prefix + "A="));
        assertThrows(IllegalArgumentException.class, () -> Codec.decode(prefix + "/"));
        assertThrows(IllegalArgumentException.class, () -> Codec.decode(prefix + "B"));
    }
}
