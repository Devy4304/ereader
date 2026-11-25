package io.github.devy4304.ereader.client;

public final class ReaderFontSize {
	public static final int MIN = 60;
	public static final int MAX = 140;
	public static final int STEP = 5;
	public static final int DEFAULT = 100;

	private ReaderFontSize() { }

	public static int clamp(int value) {
		return Math.max(MIN, Math.min(MAX, Math.round((float) value / STEP) * STEP));
	}

	public static int parse(String value) {
		return switch (value) {
			case "SMALL" -> 90;
			case "MEDIUM" -> 100;
			case "LARGE" -> 120;
			default -> {
				try { yield clamp(Integer.parseInt(value)); }
				catch (NumberFormatException e) { yield DEFAULT; }
			}
		};
	}

	public static int width(int size) {
		return Math.round(14400.0f / clamp(size));
	}

	public static int lines(int size, boolean customFont) {
		return Math.max(1, (int) ((customFont ? 1500.0f : 1900.0f) / clamp(size)));
	}
}