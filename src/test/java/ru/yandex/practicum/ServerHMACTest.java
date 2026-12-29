package ru.yandex.practicum;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"hmac.config=src/test/resources/config.json", "logging.file.name=build/http-test.log"})
class ServerHMACTest {
    private final HttpClient client = HttpClient.newHttpClient();
    @LocalServerPort
    private int port;

    @Test
    void signsAndVerifies() throws Exception {
        String signature = sign("hello");
        assertEquals("{\"ok\":true}", verify("hello", signature));
        assertEquals("{\"ok\":false}", verify("hello!", signature));
    }

    @Test
    void rejectsChangedSignature() throws Exception {
        byte[] bytes = Base64.getUrlDecoder().decode(sign("hello"));
        bytes[0] ^= 1;
        assertEquals("{\"ok\":false}", verify("hello", Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"msg\":null}", "{\"msg\":\"\"}", "{\"msg\":42}",
            "{\"msg\":\"\\uD800\"}", "{\"msg\":\"\\uDC00\"}"})
    void rejectsInvalidMessage(String json) throws Exception {
        assertEquals("{\"error\":\"invalid_msg\"}", post("/sign", json, 400));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"msg\":\"hello\"}", "{\"msg\":\"hello\",\"signature\":null}",
            "{\"msg\":\"hello\",\"signature\":42}", "{\"msg\":\"hello\",\"signature\":\"@@@\"}"})
    void rejectsInvalidSignature(String json) throws Exception {
        assertEquals("{\"error\":\"invalid_signature_format\"}", post("/verify", json, 400));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{msg:'hello'}", "{\"msg\":\"hello\"} {}"})
    void rejectsInvalidJson(String json) throws Exception {
        assertEquals("{\"error\":\"invalid_json\"}", post("/sign", json, 400));
    }

    @Test
    void acceptsWhitespaceAndUtf8AtLimit() throws Exception {
        sign(" ");
        sign("три");
    }

    @Test
    void rejectsOversizedMessage() throws Exception {
        post("/sign", "{\"msg\":\"четыре\"}", 413);
        post("/verify", "{\"msg\":\"три!\",\"signature\":\"@@@\"}", 413);
    }

    @Test
    void rejectsOversizedSignature() throws Exception {
        String json = "{\"msg\":\"hello\",\"signature\":\"" + "A".repeat(44) + "\"}";
        assertEquals("{\"error\":\"payload_too_large\"}", post("/verify", json, 413));
    }

    @Test
    void rejectsOversizedBody() throws Exception {
        post("/sign", " ".repeat(1100), 413);
    }

    @Test
    void rejectsMissingContentType() throws Exception {
        HttpResponse<String> response = send(postRequest("/sign", "{}").build());
        assertEquals(415, response.statusCode());
        assertEquals("{\"error\":\"unsupported_media_type\"}", response.body());
    }

    @Test
    void rejectsUnknownRoute() throws Exception {
        post("/sign/other", "{}", 404);
    }

    @Test
    void rejectsGet() throws Exception {
        assertEquals(405, send(HttpRequest.newBuilder(uri("/sign")).build()).statusCode());
    }

    @Test
    void logsOnlyOperationMetadata() throws Exception {
        String msg = "zx92pq";
        String signature = sign(msg);
        verify(msg, signature);
        post("/verify", "{\"msg\":\"zx92pq\",\"signature\":\"private-bad-signature\"}", 400);
        String log = Files.readString(Path.of("build/http-test.log"));
        assertTrue(log.contains("route=/verify status=200 ok=true"));
        assertTrue(log.contains("status=400 error=invalid_signature_format"));
        assertFalse(log.contains(msg));
        assertFalse(log.contains(signature));
        assertFalse(log.contains("private-bad-signature"));
        assertFalse(log.contains("AQID"));
    }

    private String sign(String msg) throws Exception {
        String response = post("/sign", "{\"msg\":\"" + msg + "\"}", 200);
        return JsonMapper.shared().readTree(response).get("signature").stringValue();
    }

    private String verify(String msg, String signature) throws Exception {
        return post("/verify", "{\"msg\":\"" + msg + "\",\"signature\":\"" + signature + "\"}", 200);
    }

    private String post(String path, String json, int expectedStatus) throws Exception {
        HttpResponse<String> response = send(postRequest(path, json).header("Content-Type", "application/json").build());
        assertEquals(expectedStatus, response.statusCode(), response.body());
        return response.body();
    }

    private HttpRequest.Builder postRequest(String path, String json) {
        return HttpRequest.newBuilder(uri(path)).POST(HttpRequest.BodyPublishers.ofString(json));
    }

    private URI uri(String path) {
        return URI.create("http://127.0.0.1:" + port + path);
    }

    private HttpResponse<String> send(HttpRequest request) throws Exception {
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
