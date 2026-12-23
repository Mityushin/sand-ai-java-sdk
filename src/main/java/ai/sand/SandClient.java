package ai.sand;

import ai.sand.Models.*;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.io.*;
import java.net.URI;
import java.net.http.*;
import java.net.http.HttpRequest.BodyPublishers;
import java.nio.file.Path;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.*;
import static java.nio.charset.StandardCharsets.UTF_8;

public final class SandClient {

	private static final String GEN = "/v2/generations", ASSETS = "/v1/assets", BATCH = "/v2/batches",
			ARK = "/compatible/ark/api/v3/contents/generations/tasks";
	static final ObjectMapper JSON = new ObjectMapper().setSerializationInclusion(JsonInclude.Include.NON_NULL)
		.disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

	private final HttpClient http;

	private final String base, key;

	private final Duration timeout;

	private SandClient(Builder b) {
		if (b.key == null || b.key.isBlank())
			throw new IllegalArgumentException("Set SAND_API_KEY or apiKey");
		key = b.key;
		base = b.base.replaceFirst("/+$", "");
		timeout = b.timeout;
		http = b.http == null ? HttpClient.newHttpClient() : b.http;
	}

	public static Builder builder() {
		return new Builder();
	}

	public static SandClient fromEnv() {
		return builder().build();
	}

	public static final class Builder {

		private String base = "https://api.sand.ai", key = System.getenv("SAND_API_KEY");

		private Duration timeout = Duration.ofMinutes(5);

		private HttpClient http;

		public Builder apiKey(String value) {
			key = value;
			return this;
		}

		public Builder baseUrl(String value) {
			base = value;
			return this;
		}

		public Builder timeout(Duration value) {
			timeout = value;
			return this;
		}

		public Builder httpClient(HttpClient value) {
			http = value;
			return this;
		}

		public SandClient build() {
			return new SandClient(this);
		}

	}

	public Generations generations() {
		return new Generations();
	}

	public Assets assets() {
		return new Assets();
	}

	public BalanceService balance() {
		return new BalanceService();
	}

	public Ark ark() {
		return new Ark();
	}

	public Batches batches() {
		return new Batches();
	}

	public final class Generations {

		public Created create(GenerationCreateParams params) {
			return await(new AsyncGenerations().create(params));
		}

		public Generation retrieve(String id) {
			return await(new AsyncGenerations().retrieve(id));
		}

	}

	public final class Assets {

		public Asset upload(Path file) {
			return await(new AsyncAssets().upload(file));
		}

		public Asset retrieve(long id) {
			return await(new AsyncAssets().retrieve(id));
		}

		public Asset delete(long id) {
			return await(new AsyncAssets().delete(id));
		}

	}

	public final class BalanceService {

		public Balance retrieve() {
			return await(new AsyncBalanceService().retrieve());
		}

	}

	public final class Ark {

		public Created create(ArkCreateParams params) {
			return await(new AsyncArk().create(params));
		}

		public ArkTask retrieve(String id) {
			return await(new AsyncArk().retrieve(id));
		}

	}

	public final class Batches {

		public Batch create(Path file, String completionWindow, String idempotencyKey) {
			return await(new AsyncBatches().create(file, completionWindow, idempotencyKey));
		}

		public Batch retrieve(String id) {
			return await(new AsyncBatches().retrieve(id));
		}

		public InputStream result(String id) {
			return await(new AsyncBatches().result(id));
		}

	}

	public Async async() {
		return new Async();
	}

	public final class Async {

		public AsyncGenerations generations() {
			return new AsyncGenerations();
		}

		public AsyncAssets assets() {
			return new AsyncAssets();
		}

		public AsyncBalanceService balance() {
			return new AsyncBalanceService();
		}

		public AsyncArk ark() {
			return new AsyncArk();
		}

		public AsyncBatches batches() {
			return new AsyncBatches();
		}

	}

	public final class AsyncGenerations {

		public CompletableFuture<Created> create(GenerationCreateParams params) {
			return send(post(GEN, params), Created.class);
		}

		public CompletableFuture<Generation> retrieve(String id) {
			return send(get(GEN + suffix(id)), Generation.class);
		}

	}

	public final class AsyncAssets {

		public CompletableFuture<Asset> upload(Path file) {
			return send(uploadFile(ASSETS, file, null, null), Asset.class);
		}

		public CompletableFuture<Asset> retrieve(long id) {
			return send(get(ASSETS + suffix("" + id)), Asset.class);
		}

		public CompletableFuture<Asset> delete(long id) {
			return send(request(ASSETS + suffix("" + id)).DELETE().build(), Asset.class);
		}

	}

	public final class AsyncBalanceService {

		public CompletableFuture<Balance> retrieve() {
			return send(get("/v1/balance"), Balance.class);
		}

	}

	public final class AsyncArk {

		public CompletableFuture<Created> create(ArkCreateParams params) {
			return send(post(ARK, params), Created.class);
		}

		public CompletableFuture<ArkTask> retrieve(String id) {
			return send(get(ARK + suffix(id)), ArkTask.class);
		}

	}

	public final class AsyncBatches {

		public CompletableFuture<Batch> create(Path file, String completionWindow, String idempotencyKey) {
			return send(uploadFile(BATCH, file, completionWindow, idempotencyKey), Batch.class);
		}

		public CompletableFuture<Batch> retrieve(String id) {
			return send(get(BATCH + suffix(id)), Batch.class);
		}

		public CompletableFuture<InputStream> result(String id) {
			return send(get(BATCH + suffix(id) + "/result"), InputStream.class);
		}

	}

	private static String suffix(String id) {
		if (!id.matches("[1-9][0-9]{0,18}") || Long.parseLong(id) <= 0)
			throw new IllegalArgumentException("Invalid ID");
		return "/" + id;
	}

	private HttpRequest.Builder request(String path) {
		return HttpRequest.newBuilder(URI.create(base + path))
			.timeout(timeout)
			.header("Authorization", "Bearer " + key);
	}

	private HttpRequest get(String path) {
		return request(path).GET().build();
	}

	private HttpRequest post(String path, Object params) {
		try {
			return request(path).header("Content-Type", "application/json")
				.POST(BodyPublishers.ofByteArray(JSON.writeValueAsBytes(params)))
				.build();
		}
		catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private HttpRequest uploadFile(String path, Path file, String window, String token) {
		String boundary = "sand-" + UUID.randomUUID();
		var builder = request(path).header("Content-Type", "multipart/form-data; boundary=" + boundary);
		if (token != null) {
			if (!token.matches("[A-Za-z0-9._-]{1,128}"))
				throw new IllegalArgumentException("Invalid Idempotency-Key");
			builder.header("Idempotency-Key", token);
		}
		String prefix = "--" + boundary + "\r\nContent-Disposition: form-data; name=";
		String fields = "";
		if (window != null) {
			if (!window.matches("[1-9][0-9]{0,2}h") || Integer.parseInt(window.substring(0, window.length() - 1)) > 168)
				throw new IllegalArgumentException("Invalid completionWindow");
			fields = prefix + "\"completionWindow\"\r\n\r\n" + window + "\r\n";
		}
		String name = file.getFileName().toString().replaceAll("[\\p{Cntrl}\"\\\\]", "_");
		String header = fields + prefix + "\"file\"; filename=\"" + name
				+ "\"\r\nContent-Type: application/octet-stream\r\n\r\n";
		try {
			return builder.POST(BodyPublishers.concat(BodyPublishers.ofString(header), BodyPublishers.ofFile(file),
					BodyPublishers.ofString("\r\n--" + boundary + "--\r\n")))
				.build();
		}
		catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private <T> CompletableFuture<T> send(HttpRequest req, Class<T> type) {
		HttpResponse.BodyHandler<Object> handler = info -> HttpResponse.BodySubscribers
			.mapping(HttpResponse.BodySubscribers.ofByteArray(), bytes -> bytes);
		if (type == InputStream.class)
			handler = info -> info.statusCode() == 200
					? HttpResponse.BodySubscribers.mapping(HttpResponse.BodySubscribers.ofInputStream(), in -> in)
					: HttpResponse.BodySubscribers.mapping(HttpResponse.BodySubscribers.ofByteArray(), bytes -> bytes);
		return http.sendAsync(req, handler).thenApply(response -> {
			if (response.body() instanceof InputStream in)
				return type.cast(in);
			byte[] bytes = (byte[]) response.body();
			if (response.statusCode() / 100 != 2) {
				JsonNode error = JSON.getNodeFactory().missingNode();
				try {
					error = JSON.readTree(bytes);
				}
				catch (IOException ignored) {
				}
				if (error.has("error"))
					error = error.get("error");
				throw new SandApiException(response.statusCode(), response.headers(), new String(bytes, UTF_8), error);
			}
			try {
				return JSON.readValue(bytes, type);
			}
			catch (IOException e) {
				throw new UncheckedIOException(e);
			}
		});
	}

	private static <T> T await(CompletableFuture<T> future) {
		try {
			return future.get();
		}
		catch (InterruptedException e) {
			future.cancel(true);
			Thread.currentThread().interrupt();
			throw new CompletionException(e);
		}
		catch (ExecutionException e) {
			if (e.getCause() instanceof RuntimeException r)
				throw r;
			if (e.getCause() instanceof IOException io)
				throw new UncheckedIOException(io);
			throw new CompletionException(e.getCause());
		}
	}

}
