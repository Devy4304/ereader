package io.github.devy4304.ereader.client;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

public class ReaderPositionsRecoveryAtomicStandaloneTest {

	public static void main(String[] args) throws Exception {
		Path dir = Files.createTempDirectory("reader-positions-recovery");
		Path file = dir.resolve("positions.properties");
		Path first = dir.resolve("first.epub");
		Path second = dir.resolve("second.epub");
		try {
			Files.writeString(file, "valid=5\nbroken=\\u12XX\n", StandardCharsets.ISO_8859_1);
			check(ReaderPositions.read(file, first, 10) == 0, "corrupt file should read as empty");
			ReaderPositions.write(file, first, 4);
			check(ReaderPositions.read(file, first, 10) == 4, "write should recover corrupt file");
			ReaderPositions.write(file, second, 7);
			check(ReaderPositions.read(file, first, 10) == 4, "other positions should survive writes");
			check(ReaderPositions.read(file, second, 10) == 7, "new position should be stored");
			check(ReaderPositions.read(file, second, 0) == 0, "empty books should return zero");

			Path targetDirectory = dir.resolve("directory-target");
			Files.createDirectory(targetDirectory);
			Path sentinel = targetDirectory.resolve("sentinel");
			Files.writeString(sentinel, "untouched");
			try {
				ReaderPositions.write(targetDirectory, first, 1);
				throw new AssertionError("writing over a directory should fail");
			} catch (IOException expected) {
				check(Files.readString(sentinel).equals("untouched"), "failed write changed target");
			}
			try (Stream<Path> entries = Files.list(dir)) {
				check(entries.count() == 2, "temporary files must be cleaned up");
			}
			Files.delete(sentinel);
			Files.delete(targetDirectory);
		} finally {
			Files.deleteIfExists(file);
			Files.delete(dir);
		}
	}

	private static void check(boolean condition, String message) {
		if (!condition) throw new AssertionError(message);
	}
}