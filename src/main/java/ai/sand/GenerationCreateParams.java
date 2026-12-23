package ai.sand;

import java.util.*;

public record GenerationCreateParams(String model, List<Part> parts, Integer duration, String aspectRatio,
		String resolution, Boolean enhancePrompt, Boolean generateAudio, Long seed, String safetyIdentifier) {

	public GenerationCreateParams {
		parts = List.copyOf(parts);
		if (model == null || model.isBlank() || parts.isEmpty() || parts.size() > 21)
			throw new IllegalArgumentException("Expected model and 1-21 items");
		if (parts.stream().filter(p -> "text".equals(p.type())).count() != 1)
			throw new IllegalArgumentException("Invalid text count");
		if (duration == null || duration == 0 || duration < -1 || aspectRatio == null || aspectRatio.isBlank())
			throw new IllegalArgumentException("Invalid duration or aspectRatio");
		if (seed != null && (seed < -1 || seed > 4294967295L))
			throw new IllegalArgumentException("Invalid seed");
	}

	public record Part(String type, String text, Source image, Source video, Source audio) {
	}

	public record Source(String assetId, String url) {
	}

	public static Builder builder() {
		return new Builder();
	}

	public static final class Builder {

		private final List<Part> parts = new ArrayList<>();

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

		private String aspectRatio;

		public Builder aspectRatio(String aspectRatio) {
			this.aspectRatio = aspectRatio;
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

		public Builder add(Part item) {
			parts.add(item);
			return this;
		}

		public Builder text(String text) {
			if (text == null || text.isBlank())
				throw new IllegalArgumentException("Empty prompt");
			return add(new Part("text", text, null, null, null));
		}

		public Builder image(String url) {

			return add(new Part("reference_image", null, new Source(null, url), null, null));
		}

		public Builder image(long id) {
			if (id <= 0)
				throw new IllegalArgumentException("Invalid asset ID");
			return add(new Part("reference_image", null, new Source(Long.toString(id), null), null, null));
		}

		public Builder video(String url) {

			return add(new Part("reference_video", null, null, new Source(null, url), null));
		}

		public Builder video(long id) {
			if (id <= 0)
				throw new IllegalArgumentException("Invalid asset ID");
			return add(new Part("reference_video", null, null, new Source(Long.toString(id), null), null));
		}

		public Builder audio(String url) {

			return add(new Part("reference_audio", null, null, null, new Source(null, url)));
		}

		public Builder audio(long id) {
			if (id <= 0)
				throw new IllegalArgumentException("Invalid asset ID");
			return add(new Part("reference_audio", null, null, null, new Source(Long.toString(id), null)));
		}

		public GenerationCreateParams build() {
			return new GenerationCreateParams(model, parts, duration, aspectRatio, resolution, enhancePrompt,
					generateAudio, seed, safetyIdentifier);
		}

	}
}
