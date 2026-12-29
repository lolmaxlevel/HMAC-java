package ru.yandex.practicum.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ConfigTest {
    @TempDir
    Path directory;

    private static final String VALID = """
            {"hmacAlg":"SHA256","secret":"AQID","listenPort":8080,"maxMsgSizeBytes":6}
            """;

    @Test
    void missingFile() {
        assertEquals("config_error: config.json not found", failure());
    }

    @ParameterizedTest
    @ValueSource(strings = {"{", "", "{} {}", "[]"})
    void invalidJson(String json) throws IOException {
        Files.writeString(directory.resolve("config.json"), json);
        assertTrue(failure().startsWith("config_error:"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"hmacAlg", "secret", "listenPort", "maxMsgSizeBytes"})
    void missingField(String field) throws IOException {
        Files.writeString(directory.resolve("config.json"), VALID.replace(field, "other"));
        assertEquals("config_error: missing " + field, failure());
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "65536", "1.5", "\"8080\""})
    void invalidPort(String port) throws IOException {
        Files.writeString(directory.resolve("config.json"), VALID.replace("8080", port));
        assertTrue(failure().contains("listenPort"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "2147483647"})
    void invalidLimit(String limit) throws IOException {
        Files.writeString(directory.resolve("config.json"), VALID.replace(":6", ":" + limit));
        assertTrue(failure().contains("maxMsgSizeBytes"));
    }

    @Test
    void invalidAlgorithm() throws IOException {
        Files.writeString(directory.resolve("config.json"), VALID.replace("SHA256", "SHA1"));
        assertTrue(failure().contains("hmacAlg"));
    }

    @Test
    void invalidSecretIsNotDisclosed() throws IOException {
        Files.writeString(directory.resolve("config.json"), VALID.replace("AQID", "private@@@"));
        assertEquals("config_error: invalid Base64 secret", failure());
    }

    @Test
    void copiesSecretInBothDirections() {
        byte[] key = {1, 2, 3};
        Config config = new Config(key, 8080, 6);
        key[0] = 0;
        config.secret()[1] = 0;
        assertArrayEquals(new byte[]{1, 2, 3}, config.secret());
    }

    private String failure() {
        return assertThrows(IllegalArgumentException.class,
                () -> Config.load(directory.resolve("config.json"))).getMessage();
    }
}
