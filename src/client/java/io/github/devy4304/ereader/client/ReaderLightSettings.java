package io.github.devy4304.ereader.client;

final class ReaderLightSettings {
	private ReaderLightSettings() {
	}

	static int tint(int brightness, int warmth) {
		int strength = Math.clamp(brightness, 0, 100) * Math.clamp(warmth, 0, 100);
		int green = 255 - 65 * strength / 10000;
		int blue = 255 - 160 * strength / 10000;
		return 0xFF000000 | 0xFF0000 | green << 8 | blue;
	}

	static int screenColor(int brightness, int warmth) {
		int alpha = Math.clamp(brightness, 0, 100) * 255 / 100;
		return tint(brightness, warmth) & 0xFFFFFF | alpha << 24;
	}

	static int textColor(int brightness, int warmth) {
		int tint = tint(brightness, warmth);
		int green = ((tint >> 8 & 0xFF) * 32 + 127) / 255;
		int blue = ((tint & 0xFF) * 32 + 127) / 255;
		return 0xFF200000 | green << 8 | blue;
	}

	static int light(int ambient, int brightness) {
		int amount = Math.clamp(brightness, 0, 100);
		int block = ambient & 0xFFFF;
		int sky = ambient >>> 16 & 0xFFFF;
		block += Math.max(0, 0xF0 - block) * amount / 100;
		sky += Math.max(0, 0xF0 - sky) * amount / 100;
		return block | sky << 16;
	}
}