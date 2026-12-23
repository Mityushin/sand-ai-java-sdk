package ai.sand;

import java.net.http.HttpHeaders;
import com.fasterxml.jackson.databind.JsonNode;

public final class SandApiException extends RuntimeException {

	private final int status;

	private final HttpHeaders headers;

	private final String body;

	private final JsonNode error;

	SandApiException(int status, HttpHeaders headers, String body, JsonNode error) {
		super("Sand HTTP " + status + " " + error.path("code").asText("") + " " + error.path("message").asText(""));
		this.status = status;
		this.headers = headers;
		this.body = body;
		this.error = error;
	}

	public int statusCode() {
		return status;
	}

	public HttpHeaders headers() {
		return headers;
	}

	public String body() {
		return body;
	}

	public JsonNode error() {
		return error;
	}

	public String code() {
		return error.path("code").asText(null);
	}

}
