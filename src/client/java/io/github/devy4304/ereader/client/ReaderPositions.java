package io.github.devy4304.ereader.client;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

final class ReaderPositions {

	private ReaderPositions() {
	}

	static int read(Path file, Path book, int pageCount) throws IOException {
		Properties positions = load(file);
		try {
			int page = Integer.parseInt(positions.getProperty(key(book), "0"));
			return Math.max(0, Math.min(page, pageCount - 1));
		} catch (NumberFormatException e) {
			return 0;
		}
	}

	static void write(Path file, Path book, int page) throws IOException {
		Properties positions = load(file);
		positions.setProperty(key(book), Integer.toString(page));
		Files.createDirectories(file.getParent());
		try (OutputStream out = Files.newOutputStream(file)) {
			positions.store(out, "E-reader positions (zero-based pages)");
		}
	}

	private static Properties load(Path file) throws IOException {
		Properties positions = new Properties();
		if (Files.exists(file)) {
			try (InputStream in = Files.newInputStream(file)) {
				positions.load(in);
			} catch (IllegalArgumentException e) {
				throw new IOException("Invalid saved reader positions", e);
			}
		}
		return positions;
	}

	private static String key(Path book) {
		return book.toAbsolutePath().normalize().toString();
	}
}