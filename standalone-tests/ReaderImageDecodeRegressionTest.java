package io.github.devy4304.ereader.client;

import com.mojang.blaze3d.platform.NativeImage;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import javax.imageio.ImageIO;

public class ReaderImageDecodeRegressionTest {
	public static void main(String[] args) throws Exception {
		for (String format : new String[] { "png", "jpeg" }) {
			BufferedImage source = new BufferedImage(3, 2, BufferedImage.TYPE_INT_RGB);
			ByteArrayOutputStream bytes = new ByteArrayOutputStream();
			if (!ImageIO.write(source, format, bytes)) throw new AssertionError(format);
			if (format.equals("jpeg")) {
				try (NativeImage ignored = NativeImage.read(bytes.toByteArray())) {
					throw new AssertionError("Original decoder unexpectedly accepted JPEG");
				} catch (IOException expected) {
				}
			}
			try (NativeImage image = ReaderImageCache.decode(bytes.toByteArray())) {
				if (image.getWidth() != 3 || image.getHeight() != 2 || image.getPixel(0, 0) != 0xFF000000)
					throw new AssertionError(format);
			}
		}
		try {
			ReaderImageCache.decode(new byte[] { 1, 2, 3 });
			throw new AssertionError("Invalid image accepted");
		} catch (IOException expected) {
		}
	}
}