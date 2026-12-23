package ai.sand;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import com.sun.net.httpserver.HttpServer;
import java.net.*;
import java.nio.file.*;
import java.util.*;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.*;

class SandClientTest {

	HttpServer server;

	SandClient client;

	volatile String route, body, auth, token;

	volatile String response = "{\"id\":9007199254740993}";

	volatile int status = 200;

	@TempDir
	Path dir;

	@BeforeEach
	void start() throws Exception {
		server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		server.createContext("/", e -> {
			try (e) {
				route = e.getRequestMethod() + " " + e.getRequestURI();
				auth = e.getRequestHeaders().getFirst("Authorization");
				token = e.getRequestHeaders().getFirst("Idempotency-Key");
				body = new String(e.getRequestBody().readAllBytes(), UTF_8);
				byte[] bytes = response.getBytes(UTF_8);
				e.sendResponseHeaders(status, bytes.length);
				e.getResponseBody().write(bytes);
			}
		});
		server.start();
		client = SandClient.builder()
			.baseUrl("http://127.0.0.1:" + server.getAddress().getPort() + "/")
			.apiKey("test")
			.build();
	}

	@AfterEach
	void stop() {
		server.stop(0);
	}

	GenerationCreateParams params() {
		return GenerationCreateParams.builder()
			.model("magi-2")
			.text("Волны")
			.image(9007199254740993L)
			.video("asset://2")
			.audio(3)
			.generateAudio(false)
			.duration(5)
			.aspectRatio("16:9")
			.seed(4294967295L)
			.build();
	}

	@Test
	void assetsAndBalance() throws Exception {
		long id = client.assets().upload(Files.writeString(dir.resolve("a.png"), "payload")).id();
		assertEquals(9007199254740993L, id);
		assertEquals("POST /v1/assets", route);
		assertEquals("Bearer test", auth);
		assertTrue(body.contains("name=\"file\"; filename=\"a.png\""));
		assertTrue(body.contains("\r\n\r\npayload\r\n--"));
		client.async().assets().retrieve(id).join();
		assertEquals("GET /v1/assets/" + id, route);
		assertEquals(id, client.assets().delete(id).id());
		assertEquals("DELETE /v1/assets/" + id, route);
		response = "{\"availableBalance\":\"1.00000001\",\"future\":true}";
		assertEquals("1.00000001", client.balance().retrieve().availableBalance().toPlainString());
		assertEquals("GET /v1/balance", route);
	}

	@Test
	void nativeApi() throws Exception {
		String id = client.generations().create(params()).id();
		assertEquals("POST /v2/generations", route);
		var json = SandClient.JSON.readTree(body);
		assertEquals("9007199254740993", json.at("/parts/1/image/assetId").textValue());
		assertEquals(4294967295L, json.get("seed").longValue());
		assertFalse(json.has("enhancePrompt"));
		response = "{\"status\":\"succeeded\",\"output\":{\"videoUrl\":\"url\"}}";
		assertEquals("url", client.async().generations().retrieve(id).join().output().videoUrl());
		assertEquals("GET /v2/generations/" + id, route);
	}

	@Test
	void ark() {
		String path = "/compatible/ark/api/v3/contents/generations/tasks";
		var params = ArkCreateParams.builder()
			.model("magi-2")
			.firstFrame(1)
			.lastFrame(2)
			.duration(5)
			.ratio("16:9")
			.enhancePrompt(false)
			.build();
		client.ark().create(params);
		assertEquals("POST " + path, route);
		assertTrue(body.contains("\"image_url\":{\"url\":\"asset://1\"}"));
		assertTrue(body.contains("\"enhance_prompt\":false"));
		response = "{\"content\":{\"video_url\":\"video\"}}";
		assertEquals("video", client.ark().retrieve("1").content().videoUrl());
		assertEquals("GET " + path + "/1", route);
	}

	@Test
	void batches() throws Exception {
		var file = dir.resolve("input.jsonl");
		BatchJsonl.write(file, List.of(new Models.BatchItem("a", params())));
		status = 202;
		client.batches().create(file, "72h", "job");
		assertEquals("POST /v2/batches", route);
		assertEquals("job", token);
		assertTrue(body.contains("\"custom_id\":\"a\""));
		assertTrue(body.contains("name=\"completionWindow\"\r\n\r\n72h"));
		status = 200;
		response = "{\"progress\":{\"total\":1}}";
		assertEquals(1, client.batches().retrieve("1").progress().total());
		assertEquals("GET /v2/batches/1", route);
		response = "{\"custom_id\":\"a\",\"status\":\"failed\",\"error\":{\"code\":\"batch_expired\"}}\n";
		try (var stream = client.async().batches().result("1").join()) {
			assertEquals("batch_expired", BatchJsonl.parse(new String(stream.readAllBytes(), UTF_8)).error().code());
		}
		assertEquals("GET /v2/batches/1/result", route);
	}

	@Test
	void errors() {
		status = 429;
		response = "{\"code\":\"limited\"}";
		assertEquals("limited", assertThrows(SandApiException.class, () -> client.balance().retrieve()).code());
		response = "{\"error\":{\"code\":\"RateLimitExceeded\"}}";
		assertEquals("RateLimitExceeded",
				assertThrows(SandApiException.class, () -> client.ark().retrieve("3")).code());
		response = "bad gateway";
		assertEquals(429, assertThrows(SandApiException.class, () -> client.batches().result("4")).statusCode());
		assertThrows(IllegalArgumentException.class, () -> client.generations().retrieve("../"));
	}

}
