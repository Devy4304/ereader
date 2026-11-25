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
			BufferedImage custom = new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB);
			for (int y = 0; y < 10; y++) for (int x = 0; x < 10; x++) custom.setRGB(x, y, Color.RED.getRGB());
			ImageIO.write(custom, "png", file.toFile());
			BufferedImage replacement = ImageIO.read(new ByteArrayInputStream(ReaderScreensaver.load(file)));
			if (replacement.getRGB(180, 192) != Color.RED.getRGB()) throw new AssertionError("replacement");
			for (int y = 384; y < 440; y++) for (int x = 0; x < 360; x++) {
				if (replacement.getRGB(x, y) != image.getRGB(x, y)) throw new AssertionError("prompt area");
			}
		} finally {
			Files.deleteIfExists(file);
			Files.deleteIfExists(directory);
		}
	}
}