# Sand AI Java SDK

[Русская документация](README.ru.md)

An unofficial Java 17+ client for [Sand AI](https://platform.sand.ai/docs/get-started/). This project is independent of Sand AI. It uses the JDK HTTP client and Jackson and works without Spring.

## Installation

Run `mvn clean install` in this repository to install the development snapshot locally. Add this dependency to your project:

```xml
<dependency>
  <groupId>io.github.mityushin</groupId>
  <artifactId>sand-ai-java-sdk</artifactId>
  <version>0.1.0-SNAPSHOT</version>
</dependency>
```

## Generate a video

Set [SAND_API_KEY](https://platform.sand.ai/docs/api-keys/) in the server environment. Generation can consume credits. Reuse the client across requests.

```java
import ai.sand.GenerationCreateParams;
import ai.sand.SandClient;

class Example {
    public static void main(String[] args) {
        var client = SandClient.fromEnv();
        var request = GenerationCreateParams.builder()
            .model("magi-2")
            .text("A slow camera pan across a coastal village at sunrise")
            .duration(5).aspectRatio("16:9")
            .build();
        var job = client.generations().create(request);
        System.out.println(job.id());
    }
}
```

Persist the ID before polling. Call `client.generations().retrieve(id)` with a delay and a deadline while the status is `queued` or `processing`. On success, download `output().videoUrl()` without the API key. Stop on `failed` or `canceled` and inspect `error()` when present. Submitting again after a lost response may create a second billable job.

## API coverage

Each service is also available through `client.async()` and returns a `CompletableFuture` for each request.

| Service | Operations |
| --- | --- |
| [Generations](https://platform.sand.ai/docs/create-generation/) | `create`, `retrieve` |
| [Assets](https://platform.sand.ai/docs/upload-asset/) | `upload`, `retrieve`, `delete` |
| [Balance](https://platform.sand.ai/docs/get-balance/) | `retrieve` |
| [Ark](https://platform.sand.ai/docs/ark-generations/) | `create`, `retrieve` |
| [Batches](https://platform.sand.ai/docs/batches/) | `create`, `retrieve`, `result` |

For media references, pass an asset ID or URL to `image()`, `video()` or `audio()`. Ark also supports `firstFrame()` and `lastFrame()`.

```java
var asset = client.assets().upload(java.nio.file.Path.of("start.png"));
var task = client.ark().create(ai.sand.ArkCreateParams.builder()
    .model("magi-2").firstFrame(asset.id()).text("The camera pulls back")
    .duration(5).ratio("16:9").build());
var status = client.async().ark().retrieve(task.id());
```

## Offline batches

Use a fresh input file and a unique idempotency key for each new batch. Reuse that key for retries of the same submission.

```java
var input = java.nio.file.Path.of("input.jsonl");
ai.sand.BatchJsonl.write(input, java.util.List.of(new ai.sand.Models.BatchItem("clip-1", request)));
var batch = client.batches().create(input, "72h", "example-run-001");
if ("finished".equals(client.batches().retrieve(batch.id()).status())) {
    try (var stream = client.batches().result(batch.id())) {
        java.nio.file.Files.copy(stream, java.nio.file.Path.of("result.jsonl"));
    }
}
```

Before completion the result stream may be partial or empty. Parse individual lines with `BatchJsonl.parse(line)`. HTTP failures raise `SandApiException` with the status, headers, error and response body. Tests use a local HTTP server and require no credentials.

For Spring Boot, see [Spring AI Sand AI](https://github.com/Mityushin/spring-ai-sand-ai).

Licensed under the [MIT License](LICENSE).

## Development

Run `mvn verify` to check Java formatting, run tests and build the binary, source and Javadoc JARs. Use `mvn spring-javaformat:apply` to format Java and `python3 tools/format_pom.py --check` to check the POM.

The optional `release` profile requires release versions, GPG signing and Maven Central credentials. Normal builds do not publish artifacts.
