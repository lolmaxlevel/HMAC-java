package ru.yandex.practicum.service;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

class HmacServiceTest {
    private final HmacService service = new HmacService(new byte[]{1, 2, 3}, 6);

    @Test
    void matchesRfc4231CaseOne() {
        byte[] key = new byte[20];
        Arrays.fill(key, (byte) 0x0b);
        assertEquals("sDRMYdjbOFNcqK_OrwvxK4gdwgDJgz2nJuk3bC4yz_c",
                new HmacService(key, 8).sign("Hi There"));
    }

    @Test
    void enforcesUtf8ByteLimitForSigningAndVerification() {
        String signature = service.sign("три");
        assertTrue(service.verify("три", signature));
        assertThrows(MessageTooLargeException.class, () -> service.sign("три!"));
        assertThrows(MessageTooLargeException.class, () -> service.verify("три!", signature));
    }

    @Test
    void signsDeterministicallyAndVerifiesOriginalMessage() {
        String signature = service.sign("hello");
        assertEquals(signature, service.sign("hello"));
        assertTrue(service.verify("hello", signature));
        assertFalse(service.verify("hello!", signature));
    }

    @Test
    void rejectsChangedSignatureByte() {
        byte[] bytes = Codec.decode(service.sign("hello"));
        bytes[0] ^= 1;
        assertFalse(service.verify("hello", Codec.encode(bytes)));
    }

    @Test
    void rejectsUnpairedSurrogates() {
        assertThrows(InvalidMessageException.class, () -> service.sign("\uD800"));
        assertThrows(InvalidMessageException.class, () -> service.verify("\uDC00", "@@@"));
        assertTrue(service.verify("😀", service.sign("😀")));
    }

    @Test
    void enforcesSignatureLimitWithRoomForValidSignatures() {
        assertThrows(MessageTooLargeException.class, () -> service.verify("hello", "A".repeat(44)));
        HmacService larger = new HmacService(new byte[]{1, 2, 3}, 50);
        assertThrows(InvalidSignatureException.class, () -> larger.verify("hello", "A".repeat(50)));
        assertThrows(MessageTooLargeException.class, () -> larger.verify("hello", "A".repeat(51)));
    }

    @Test
    void signsConcurrently() {
        String signature = service.sign("hello");
        java.util.stream.IntStream.range(0, 100).parallel()
                .forEach(_ -> assertEquals(signature, service.sign("hello")));
    }

    @Test
    void rejectsInvalidInputs() {
        assertThrows(IllegalArgumentException.class, () -> service.sign(""));
        assertThrows(IllegalArgumentException.class, () -> service.sign(null));
        assertThrows(IllegalArgumentException.class, () -> service.verify("hello", "@@@"));
    }
}
