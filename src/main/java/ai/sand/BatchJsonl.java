package ai.sand;

import java.io.*;
import java.nio.file.*;
import ai.sand.Models.*;

public final class BatchJsonl {

	private BatchJsonl() {
	}

	public static void write(Path file, Iterable<BatchItem> items) throws IOException {
		try (var writer = Files.newBufferedWriter(file, StandardOpenOption.CREATE_NEW)) {
			for (var item : items) {
				writer.write(SandClient.JSON.writeValueAsString(item));
				writer.write('\n');
			}
		}
	}

	public static BatchResult parse(String line) throws IOException {
		return SandClient.JSON.readValue(line, BatchResult.class);
	}

}
