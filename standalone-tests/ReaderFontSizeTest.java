package io.github.devy4304.ereader.client;

public class ReaderFontSizeTest {
	public static void main(String[] args) {
		check(ReaderFontSize.parse("SMALL") == 90);
		check(ReaderFontSize.parse("MEDIUM") == 100);
		check(ReaderFontSize.parse("LARGE") == 120);
		check(ReaderFontSize.parse("bad") == 100);
		check(ReaderFontSize.parse("-100") == 60);
		check(ReaderFontSize.parse("999") == 140);
		check(ReaderFontSize.parse("73") == 75);
		check(ReaderFontSize.width(90) == 160);
		check(ReaderFontSize.width(100) == 144);
		check(ReaderFontSize.width(120) == 120);
		for (boolean custom : new boolean[] { false, true }) {
			check(ReaderFontSize.lines(60, custom) > ReaderFontSize.lines(90, custom));
			for (int size = ReaderFontSize.MIN; size < ReaderFontSize.MAX; size += ReaderFontSize.STEP) {
				check(ReaderFontSize.width(size) >= ReaderFontSize.width(size + ReaderFontSize.STEP));
				check(ReaderFontSize.lines(size, custom) >= ReaderFontSize.lines(size + ReaderFontSize.STEP, custom));
			}
		}
	}

	private static void check(boolean condition) {
		if (!condition) throw new AssertionError();
	}
}