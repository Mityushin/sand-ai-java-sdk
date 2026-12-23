package ai.sand;

import java.util.*;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record ArkCreateParams(String model, List<Part> content, Integer duration, String ratio, String resolution,
		Boolean enhancePrompt, Boolean generateAudio, Long seed, String safetyIdentifier,
		String omniReferenceTaskType) {

	public ArkCreateParams {
		content = List.copyOf(content);
		if (model == null || model.isBlank() || content.isEmpty() || content.size() > 21)
			throw new IllegalArgumentException("Expected model and 1-21 items");
		if (content.stream().filter(p -> "text".equals(p.type())).count() > 1)
			throw new IllegalArgumentException("Invalid text count");

		if (seed != null && (seed < -1 || seed > 4294967295L))
			throw new IllegalArgumentException("Invalid seed");
	}
	@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
	public record Part(String type, String text, String role, Source imageUrl, Source videoUrl, Source audioUrl) {
	}

	public record Source(String url) {
	}

	public static Builder builder() {
		return new Builder();
	}

	public static final class Builder {

		private final List<Part> content = new ArrayList<>();

		private String model;

		public Builder model(String model) {
			this.model = model;
			return this;
		}

		private Integer duration;

		public Builder duration(Integer duration) {
			this.duration = duration;
			return this;
		}

		private String ratio;

		public Builder ratio(String ratio) {
			this.ratio = ratio;
			return this;
		}

		private String resolution;

		public Builder resolution(String resolution) {
			this.resolution = resolution;
			return this;
		}

		private Boolean enhancePrompt;

		public Builder enhancePrompt(Boolean enhancePrompt) {
			this.enhancePrompt = enhancePrompt;
			return this;
		}

		private Boolean generateAudio;

		public Builder generateAudio(Boolean generateAudio) {
			this.generateAudio = generateAudio;
			return this;
		}

		private Long seed;

		public Builder seed(Long seed) {
			this.seed = seed;
			return this;
		}

		private String safetyIdentifier;

		public Builder safetyIdentifier(String safetyIdentifier) {
			this.safetyIdentifier = safetyIdentifier;
			return this;
		}

		private String omniReferenceTaskType;

		public Builder omniReferenceTaskType(String omniReferenceTaskType) {
			this.omniReferenceTaskType = omniReferenceTaskType;
			return this;
		}

		public Builder add(Part item) {
			content.add(item);
			return this;
		}

		public Builder text(String text) {
			if (text == null || text.isBlank())
				throw new IllegalArgumentException("Empty prompt");
			return add(new Part("text", text, null, null, null, null));
		}

		public Builder image(String url) {

			return add(new Part("image_url", null, "reference_image", new Source(url), null, null));
		}

		public Builder image(long id) {
			if (id <= 0)
				throw new IllegalArgumentException("Invalid asset ID");
			return add(new Part("image_url", null, "reference_image", new Source("asset://" + id), null, null));
		}

		public Builder video(String url) {

			return add(new Part("video_url", null, "reference_video", null, new Source(url), null));
		}

		public Builder video(long id) {
			if (id <= 0)
				throw new IllegalArgumentException("Invalid asset ID");
			return add(new Part("video_url", null, "reference_video", null, new Source("asset://" + id), null));
		}

		public Builder audio(String url) {

			return add(new Part("audio_url", null, "reference_audio", null, null, new Source(url)));
		}

		public Builder audio(long id) {
			if (id <= 0)
				throw new IllegalArgumentException("Invalid asset ID");
			return add(new Part("audio_url", null, "reference_audio", null, null, new Source("asset://" + id)));
		}

		public Builder firstFrame(String url) {

			return add(new Part("image_url", null, "first_frame", new Source(url), null, null));
		}

		public Builder firstFrame(long id) {
			if (id <= 0)
				throw new IllegalArgumentException("Invalid asset ID");
			return add(new Part("image_url", null, "first_frame", new Source("asset://" + id), null, null));
		}

		public Builder lastFrame(String url) {

			return add(new Part("image_url", null, "last_frame", new Source(url), null, null));
		}

		public Builder lastFrame(long id) {
			if (id <= 0)
				throw new IllegalArgumentException("Invalid asset ID");
			return add(new Part("image_url", null, "last_frame", new Source("asset://" + id), null, null));
		}

		public ArkCreateParams build() {
			return new ArkCreateParams(model, content, duration, ratio, resolution, enhancePrompt, generateAudio, seed,
					safetyIdentifier, omniReferenceTaskType);
		}

	}
}
