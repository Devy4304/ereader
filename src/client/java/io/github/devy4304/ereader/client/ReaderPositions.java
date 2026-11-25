package io.github.devy4304.ereader.client;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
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
		Path target = file.toAbsolutePath();
		Path directory = target.getParent();
		Files.createDirectories(directory);
		Path temporary = Files.createTempFile(directory, ".reader-positions-", ".tmp");
		try {
			try (OutputStream out = Files.newOutputStream(temporary)) {
				positions.store(out, "E-reader positions (zero-based pages)");
			}
			Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
		} finally {
			Files.deleteIfExists(temporary);
		}
	}

	private static Properties load(Path file) throws IOException {
		Properties positions = new Properties();
		try (InputStream in = Files.newInputStream(file)) {
			positions.load(in);
		} catch (NoSuchFileException e) {
			return positions;
		} catch (IllegalArgumentException e) {
			positions.clear();
		}
		return positions;
	}

	private static String key(Path book) {
		return book.toAbsolutePath().normalize().toString();
	}
}