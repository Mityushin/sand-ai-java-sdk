# Sand AI Java SDK

Неофициальный клиент для Java 17+. Использует JDK HttpClient и Jackson.

## Подключение

В каталоге SDK выполните `mvn install`. В приложении добавьте зависимость:

```xml
<dependency>
  <groupId>io.github.mityushin</groupId>
  <artifactId>sand-ai-java-sdk</artifactId>
  <version>0.1.0-SNAPSHOT</version>
</dependency>
```

Создайте ключ в [консоли Sand AI](https://platform.sand.ai/docs/api-keys/) и передайте его серверному процессу через SAND_API_KEY. Используйте один экземпляр клиента для нескольких запросов. Альтернативный способ настройки — `SandClient.builder().apiKey(key).timeout(Duration.ofMinutes(2)).build()`. Для своего шлюза укажите доверенный корневой URL через baseUrl. Клиент отправляет туда ключ.

## Генерация видео

Примеры используют импорты `ai.sand.*`, `java.nio.file.*`, `java.util.List`, `java.io.*` и `java.time.Duration`. Вызовы создания могут расходовать баланс.

```java
var client = SandClient.fromEnv();
var balance = client.balance().retrieve();
var asset = client.assets().upload(Path.of("reference.png"));
var reference = client.assets().retrieve(asset.id());

var params = GenerationCreateParams.builder()
    .model("magi-2")
    .text("Волны медленно накатывают на каменистый берег")
    .image(asset.id())
    .duration(5).aspectRatio("16:9")
    .generateAudio(true).build();
var created = client.generations().create(params);
var generation = client.generations().retrieve(created.id());
if ("succeeded".equals(generation.status())) {
    String videoUrl = generation.output().videoUrl();
    // Скачайте видео отдельным HTTP-клиентом без ключа Sand AI.
}
// После завершения всех задач, использующих этот файл:
// client.assets().delete(asset.id());
```

При queued или processing повторяйте retrieve с паузой и общим ограничением времени. При failed проверьте error(), при canceled остановите опрос. Для генерации из текста уберите image(). Методы image(), video(), audio() принимают числовой ID или строку URL. Сохраняйте ID без преобразования в double.

## Ark

```java
var task = client.ark().create(ArkCreateParams.builder()
    .model("magi-2").firstFrame(asset.id())
    .text("Камера поднимается над берегом")
    .duration(5).ratio("16:9").build());
var future = client.async().ark().retrieve(task.id());
future.thenAccept(result -> System.out.println(result.status())).join();
```

Все сервисы доступны через client.async() с теми же методами и результатами в CompletableFuture. Ark поддерживает также lastFrame(), image(), video(), audio(). Опрос продолжают при queued и running.

## Пакетная генерация

```java
var input = Path.of("input.jsonl");
BatchJsonl.write(input, List.of(new Models.BatchItem("clip-1", params)));
var batch = client.batches().create(input, "72h", "my-job-001");
var snapshot = client.batches().retrieve(batch.id());
if ("finished".equals(snapshot.status())) {
    try (var reader = new BufferedReader(new InputStreamReader(
            client.batches().result(batch.id()), java.nio.charset.StandardCharsets.UTF_8))) {
        for (String line; (line = reader.readLine()) != null;) {
            var item = BatchJsonl.parse(line);
            System.out.println(item.customId() + " " + item.status());
        }
    }
}
```

BatchJsonl.write создаёт новый файл. Для готового JSONL вызывайте create напрямую. Окно выполнения и Idempotency-Key допускают null. Сохраняйте собственный уникальный ключ для каждой новой партии и повторно используйте его при повторе той же отправки. До finished поток содержит только готовые результаты и может быть пустым. Закрывайте его через try-with-resources.

## Ошибки и тесты

SandApiException предоставляет statusCode(), code(), error(), headers() и body(). Сбой отдельной задачи при HTTP 200 отражается в статусе результата. При join() причину исключения ищите в CompletionException.getCause(). Ошибки чтения файлов могут возникать до возврата future. Проверку ограничений конкретной модели выполняет сервер. SDK не повторяет создание автоматически. При потере ответа повторная генерация может привести к двойному списанию.

`mvn test` использует локальный HTTP-сервер без реального ключа.

[Quickstart](https://platform.sand.ai/docs/get-started/) · [Generations](https://platform.sand.ai/docs/create-generation/) · [Assets](https://platform.sand.ai/docs/upload-asset/) · [Balance](https://platform.sand.ai/docs/get-balance/) · [Ark](https://platform.sand.ai/docs/ark-generations/) · [Batch](https://platform.sand.ai/docs/batches/) · [SandAI-org](https://github.com/SandAI-org)
