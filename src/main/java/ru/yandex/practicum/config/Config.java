package ru.yandex.practicum.config;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.AccessDeniedException;
import java.nio.file.Path;
import java.util.Base64;

public record Config(byte[] secret, int listenPort, int maxMsgSizeBytes) {
    private static final int JSON_OVERHEAD_BYTES = 1024;
    private static final int MAX_MESSAGE_BYTES = Integer.MAX_VALUE - JSON_OVERHEAD_BYTES - 1;

    public Config {
        secret = secret.clone();
    }

    @Override
    public byte[] secret() {
        return secret.clone();
    }

    public int bodyLimitBytes() {
        return maxMsgSizeBytes + JSON_OVERHEAD_BYTES;
    }

    public static Config load(Path path) {
        JsonNode json;
        try {
            json = JsonMapper.builder().enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                    .build().readTree(Files.readString(path));
        } catch (NoSuchFileException e) {
            throw error("config.json not found");
        } catch (AccessDeniedException e) {
            throw error("access denied to config.json");
        } catch (IOException e) {
            throw error("cannot read config.json");
        } catch (JacksonException e) {
            throw error("invalid JSON");
        }
        if (!json.isObject()) {
            throw error("expected a JSON object");
        }
        JsonNode algorithm = field(json, "hmacAlg");
        if (!algorithm.isString() || !"SHA256".equals(algorithm.stringValue())) {
            throw error("hmacAlg must be SHA256");
        }
        int port = positiveInt(json, "listenPort", 65535);
        int limit = positiveInt(json, "maxMsgSizeBytes", MAX_MESSAGE_BYTES);
        JsonNode secret = field(json, "secret");
        if (!secret.isString()) {
            throw error("secret must be a Base64 string");
        }
        String encoded = secret.stringValue();
        byte[] key;
        try {
            key = Base64.getDecoder().decode(encoded);
        } catch (IllegalArgumentException e) {
            throw error("invalid Base64 secret");
        }
        if (key.length == 0 || !Base64.getEncoder().encodeToString(key).equals(encoded)) {
            throw error("invalid Base64 secret");
        }
        return new Config(key, port, limit);
    }

    private static JsonNode field(JsonNode json, String name) {
        JsonNode value = json.get(name);
        if (value == null || value.isNull()) {
            throw error("missing " + name);
        }
        return value;
    }

    private static int positiveInt(JsonNode json, String name, int maximum) {
        JsonNode value = field(json, name);
        if (!value.isIntegralNumber() || !value.canConvertToInt()
                || value.intValue() < 1 || value.intValue() > maximum) {
            throw error(name + " must be an integer between 1 and " + maximum);
        }
        return value.intValue();
    }

    private static IllegalArgumentException error(String message) {
        return new IllegalArgumentException("config_error: " + message);
    }
}
