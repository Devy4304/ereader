package io.github.devy4304.ereader.client;

public class ReaderImageGrayscaleStandaloneTest {
	public static void main(String[] args) {
		check(0xFF000000, 0xFF000000);
		check(0xFFFFFFFF, 0xFFFFFFFF);
		check(0xFFFF0000, 0xFF4C4C4C);
		check(0xFF00FF00, 0xFF969696);
		check(0xFF0000FF, 0xFF1D1D1D);
		check(0x80123456, 0x802E2E2E);
		check(0x0000FF00, 0x00969696);
	}

	private static void check(int input, int expected) {
		int actual = ReaderImageCache.grayscale(input);
		if (actual != expected) throw new AssertionError(Integer.toHexString(actual) + " != " + Integer.toHexString(expected));
	}
}