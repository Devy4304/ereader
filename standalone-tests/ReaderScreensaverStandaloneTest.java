package io.github.devy4304.ereader.client;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import javax.imageio.ImageIO;

public class ReaderScreensaverStandaloneTest {
	public static void main(String[] args) throws Exception {
		Path directory = Files.createTempDirectory(Path.of("."), "screensaver-test");
		Path file = directory.resolve("screensaver.png");
		try {
			byte[] builtin = ReaderScreensaver.load(file);
			BufferedImage image = ImageIO.read(new ByteArrayInputStream(builtin));
			if (image.getWidth() != 360 || image.getHeight() != 440) throw new AssertionError("dimensions");
			Files.writeString(file, "not an image");
			if (!Arrays.equals(builtin, ReaderScreensaver.load(file))) throw new AssertionError("invalid fallback");
			BufferedImage custom = new BufferedImage(360, 440, BufferedImage.TYPE_INT_RGB);
			for (int y = 0; y < 440; y++) for (int x = 0; x < 360; x++) custom.setRGB(x, y, Color.BLACK.getRGB());
			ImageIO.write(custom, "png", file.toFile());
			BufferedImage replacement = ImageIO.read(new ByteArrayInputStream(ReaderScreensaver.load(file)));
			if (replacement.getRGB(180, 192) != Color.BLACK.getRGB() || replacement.getRGB(10, 430) != Color.BLACK.getRGB()) throw new AssertionError("art fills screen");
			if (replacement.getRGB(60, 400) != new Color(235, 235, 231).getRGB()) throw new AssertionError("prompt contrast background");
			int minX = 360, maxX = -1, minY = 440, maxY = -1;
			for (int y = 388; y < 424; y++) for (int x = 52; x < 308; x++) {
				if (replacement.getRGB(x, y) == new Color(42, 42, 42).getRGB()) {
					minX = Math.min(minX, x);
					maxX = Math.max(maxX, x);
					minY = Math.min(minY, y);
					maxY = Math.max(maxY, y);
				}
			}
			if (maxX < 0) throw new AssertionError("prompt text");
			if (Math.abs((minX + maxX) - (52 + 307)) > 4 || Math.abs((minY + maxY) - (388 + 423)) > 4) {
				throw new AssertionError("prompt not centered in background: " + minX + "," + maxX + "," + minY + "," + maxY);
			}
		} finally {
			Files.deleteIfExists(file);
			Files.deleteIfExists(directory);
		}
	}
}