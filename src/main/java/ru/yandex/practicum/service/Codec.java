package ru.yandex.practicum.service;

import java.util.Base64;

final class Codec {
    static final int SIGNATURE_LENGTH = 43;
    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();

    private Codec() {
    }

    static String encode(byte[] bytes) {
        return ENCODER.encodeToString(bytes);
    }

    static byte[] decode(String signature) {
        if (signature == null || signature.length() != SIGNATURE_LENGTH) {
            throw new InvalidSignatureException();
        }
        byte[] bytes;
        try {
            bytes = DECODER.decode(signature);
        } catch (IllegalArgumentException e) {
            throw new InvalidSignatureException();
        }
        // Reject non-zero unused bits in the last Base64 character.
        if (!encode(bytes).equals(signature)) {
            throw new InvalidSignatureException();
        }
        return bytes;
    }
}
