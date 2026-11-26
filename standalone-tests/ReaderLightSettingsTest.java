package io.github.devy4304.ereader.client;

public class ReaderLightSettingsTest {
	public static void main(String[] args) {
		check(ReaderLightSettings.screenColor(100, 0) == 0xFFFFFFFF);
		check(ReaderLightSettings.screenColor(0, 100) == 0x00FFFFFF);
		check(ReaderLightSettings.tint(100, 100) == 0xFFFFBE5F);
		check(ReaderLightSettings.tint(0, 100) == 0xFFFFFFFF);
		check(ReaderLightSettings.textColor(100, 0) == 0xFF202020);
		check(ReaderLightSettings.textColor(0, 100) == 0xFF202020);
		check(ReaderLightSettings.textColor(100, 100) == 0xFF20180C);
		check(ReaderLightSettings.textColor(50, 100) == 0xFF201C16);
		check(ReaderLightSettings.light(0, 0) == 0);
		check(ReaderLightSettings.light(0, 100) == 0xF000F0);
		check(ReaderLightSettings.light(0xF00020, 50) == 0xF00088);
		check(ReaderLightSettings.light(0, -1) == 0);
		check(ReaderLightSettings.screenColor(200, 0) == 0xFFFFFFFF);
	}

	private static void check(boolean condition) {
		if (!condition) throw new AssertionError();
	}
}