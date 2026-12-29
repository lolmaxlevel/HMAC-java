package ru.yandex.practicum.service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.CharBuffer;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;

public final class HmacService {
    private static final String ALGORITHM = "HmacSHA256";
    private final SecretKeySpec key;
    private final int maxMsgSizeBytes;

    public HmacService(byte[] secret, int maxMsgSizeBytes) {
        key = new SecretKeySpec(secret, ALGORITHM);
        this.maxMsgSizeBytes = maxMsgSizeBytes;
    }

    public String sign(String msg) {
        return Codec.encode(computeMac(messageBytes(msg)));
    }

    public boolean verify(String msg, String signature) {
        ByteBuffer bytes = messageBytes(msg);
        if (signature != null && signature.getBytes(StandardCharsets.UTF_8).length > Math.max(maxMsgSizeBytes, Codec.SIGNATURE_LENGTH)) {
            throw new MessageTooLargeException();
        }
        byte[] supplied = Codec.decode(signature);
        return MessageDigest.isEqual(computeMac(bytes), supplied);
    }

    private ByteBuffer messageBytes(String msg) {
        if (msg == null || msg.isEmpty()) {
            throw new InvalidMessageException();
        }
        ByteBuffer bytes;
        try {
            bytes = StandardCharsets.UTF_8.newEncoder().encode(CharBuffer.wrap(msg));
        } catch (CharacterCodingException e) {
            throw new InvalidMessageException();
        }
        if (bytes.remaining() > maxMsgSizeBytes) {
            throw new MessageTooLargeException();
        }
        return bytes;
    }

    private byte[] computeMac(ByteBuffer bytes) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(key);
            mac.update(bytes);
            return mac.doFinal();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Cannot compute HMAC-SHA256", e);
        }
    }
}
