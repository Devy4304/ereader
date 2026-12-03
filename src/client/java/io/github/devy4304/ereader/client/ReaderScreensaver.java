package io.github.devy4304.ereader.client;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

final class ReaderScreensaver {
	private static final int WIDTH = 360, ART_HEIGHT = 384, HEIGHT = 440;
	private static final byte[] BUILTIN = compose(null);
	private static byte[] current = BUILTIN;
	private static Path lastPath;
	private static long lastCheck;
	private static BasicFileAttributes lastAttributes;

	private ReaderScreensaver() {
	}

	static byte[] image(Path gameDirectory) {
		Path path = gameDirectory.resolve("ereader").resolve("screensaver.png");
		long now = System.nanoTime();
		if (!path.equals(lastPath) || now - lastCheck >= 2_000_000_000L) {
			boolean changedPath = !path.equals(lastPath);
			lastPath = path;
			lastCheck = now;
			try {
				BasicFileAttributes attributes = Files.readAttributes(path, BasicFileAttributes.class);
				if (changedPath || lastAttributes == null || attributes.size() != lastAttributes.size()
						|| !attributes.lastModifiedTime().equals(lastAttributes.lastModifiedTime())
						|| !java.util.Objects.equals(attributes.fileKey(), lastAttributes.fileKey())) {
					current = load(path);
				}
				lastAttributes = attributes;
			} catch (IOException | SecurityException e) {
				lastAttributes = null;
				current = BUILTIN;
			}
		}
		return current;
	}

	static byte[] load(Path path) {
		try {
			if (!Files.isRegularFile(path) || Files.size(path) > 16 * 1024 * 1024) return BUILTIN;
			try (ImageInputStream input = ImageIO.createImageInputStream(path.toFile())) {
				if (input == null) return BUILTIN;
				var readers = ImageIO.getImageReaders(input);
				if (!readers.hasNext()) return BUILTIN;
				ImageReader reader = readers.next();
				try {
					reader.setInput(input, true, true);
					int width = reader.getWidth(0), height = reader.getHeight(0);
					if (width <= 0 || height <= 0 || (long) width * height > 16_000_000) return BUILTIN;
					BufferedImage image = reader.read(0);
					return image == null ? BUILTIN : compose(image);
				} finally {
					reader.dispose();
				}
			}
		} catch (IOException | RuntimeException e) {
			return BUILTIN;
		}
	}

	private static byte[] compose(BufferedImage custom) {
		BufferedImage canvas = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
		Graphics2D g = canvas.createGraphics();
		try {
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
			g.setColor(new Color(235, 235, 231));
			g.fillRect(0, 0, WIDTH, HEIGHT);
			if (custom == null) {
				g.scale(1, (double) HEIGHT / ART_HEIGHT);
				drawBuiltin(g);
				g.scale(1, (double) ART_HEIGHT / HEIGHT);
			} else {
				double scale = Math.min((double) WIDTH / custom.getWidth(), (double) HEIGHT / custom.getHeight());
				int w = Math.max(1, (int) Math.round(custom.getWidth() * scale));
				int h = Math.max(1, (int) Math.round(custom.getHeight() * scale));
				g.drawImage(custom, (WIDTH - w) / 2, (HEIGHT - h) / 2, w, h, null);
			}
			g.setColor(new Color(235, 235, 231));
			g.fillRoundRect(52, 388, 256, 36, 12, 12);
			g.setColor(new Color(42, 42, 42));
			g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 19));
			String prompt = "Press R to open library";
			var glyphs = g.getFont().createGlyphVector(g.getFontRenderContext(), prompt);
			var bounds = glyphs.getPixelBounds(g.getFontRenderContext(), 0, 0);
			int x = (WIDTH - bounds.width) / 2 - bounds.x;
			int y = 388 + (36 - bounds.height) / 2 - bounds.y;
			g.drawGlyphVector(glyphs, x, y);
		} finally {
			g.dispose();
		}
		try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
			if (!ImageIO.write(canvas, "png", out)) throw new IllegalStateException("PNG encoder unavailable");
			return out.toByteArray();
		} catch (IOException e) {
			throw new IllegalStateException("Could not create screensaver", e);
		}
	}

	private static void drawBuiltin(Graphics2D g) {
		g.setColor(new Color(218, 218, 214));
		g.fillRect(0, 0, WIDTH, ART_HEIGHT);
		g.setColor(new Color(246, 246, 241));
		g.fillOval(123, 51, 114, 114);
		g.setColor(new Color(167, 167, 164));
		g.fillPolygon(new int[]{0, 95, 160, 250, 360, 360, 0}, new int[]{290, 160, 250, 143, 279, 384, 384}, 7);
		g.setColor(new Color(112, 112, 110));
		g.fillPolygon(new int[]{0, 90, 180, 260, 360, 360, 0}, new int[]{307, 235, 313, 220, 290, 384, 384}, 7);
		g.setColor(new Color(55, 55, 55));
		g.fillPolygon(new int[]{0, 83, 171, 260, 360, 360, 0}, new int[]{352, 300, 348, 290, 333, 384, 384}, 7);
		g.setColor(new Color(241, 241, 237));
		g.setStroke(new BasicStroke(2));
		g.drawRect(17, 17, WIDTH - 34, ART_HEIGHT - 34);
	}
}