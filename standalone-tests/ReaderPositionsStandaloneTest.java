package io.github.devy4304.ereader.client;

import java.nio.file.Files;
import java.nio.file.Path;

public class ReaderPositionsStandaloneTest {
	public static void main(String[] args) throws Exception {
		Path dir = Files.createTempDirectory("reader-positions-test");
		Path file = dir.resolve("positions.properties");
		Path first = dir.resolve("first.epub");
		Path second = dir.resolve("second.txt");
		try {
			check(ReaderPositions.read(file, first, 20), 0);
			ReaderPositions.write(file, first, 12);
			ReaderPositions.write(file, second, 3);
			check(ReaderPositions.read(file, first, 20), 12);
			check(ReaderPositions.read(file, first, 5), 4);
			check(ReaderPositions.read(file, second, 20), 3);
			ReaderPositions.write(file, first, -1);
			check(ReaderPositions.read(file, first, 20), 0);
		} finally {
			Files.deleteIfExists(file);
			Files.delete(dir);
		}
	}

	private static void check(int actual, int expected) {
		if (actual != expected) throw new AssertionError(actual + " != " + expected);
	}
}