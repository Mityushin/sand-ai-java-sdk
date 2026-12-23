package ai.sand;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import java.math.BigDecimal;

public final class Models {

	private Models() {
	}

	public record Created(String id) {
	}

	public record Asset(long id, String url) {
	}

	public record Balance(BigDecimal availableBalance, String currency, String asOf) {
	}

	public record Failure(String code, String message) {
	}

	public record Output(String videoUrl, String urlExpiresAt, Integer duration, String aspectRatio, String resolution,
			Long seed, Integer width, Integer height, Double mediaDuration) {
	}

	public record Generation(String id, String status, Output output, Failure error, String createdAt,
			String safetyIdentifier) {
	}

	public record ArkContent(@JsonProperty("video_url") String videoUrl) {
	}

	@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
	public record ArkTask(String id, String model, String status, long createdAt, long updatedAt, String serviceTier,
			Boolean draft, ArkContent content, Failure error, Integer duration, Integer framespersecond, Long seed,
			String resolution, String ratio, Boolean generateAudio, String safetyIdentifier) {
	}

	public record Batch(String id, String status, Integer totalCount, String completionWindow, String createdAt,
			String expiresAt, String finishedAt, String finishReason, Pause pause, Progress progress) {
	}

	public record Pause(String reason, String pausedAt, String expiresAt) {
	}

	public record Progress(int total, int completed, int running, int pending, int succeeded, int failed,
			double ratio) {
	}

	public record BatchItem(@JsonProperty("custom_id") String customId, GenerationCreateParams body) {
	}

	public record BatchResult(@JsonProperty("custom_id") String customId, @JsonProperty("task_id") String taskId,
			String status, Output output, Failure error, String completedAt) {
	}

}
