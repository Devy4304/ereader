package io.github.devy4304.ereader.client;

import com.mojang.blaze3d.platform.NativeImage;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.zip.CRC32;
import javax.imageio.ImageIO;

public class ReaderImageSafetyStandaloneTest {
	public static void main(String[] args) throws Exception {
		for (String format : new String[] { "png", "jpeg" }) {
			ByteArrayOutputStream output = new ByteArrayOutputStream();
			if (!ImageIO.write(new BufferedImage(3, 2, BufferedImage.TYPE_INT_RGB), format, output)) throw new AssertionError(format);
			byte[] bytes = output.toByteArray();
			try (NativeImage image = ReaderImageCache.decode(bytes)) {
				if (image.getWidth() != 3 || image.getHeight() != 2) throw new AssertionError(format);
			}
			if (format.equals("png")) {
				writeInt(bytes, 16, 50000);
				writeInt(bytes, 20, 50000);
				CRC32 crc = new CRC32();
				crc.update(bytes, 12, 17);
				writeInt(bytes, 29, (int) crc.getValue());
			} else {
				int sof = 2;
				while (sof < bytes.length - 9) {
					if ((bytes[sof] & 255) == 255 && (bytes[sof + 1] & 255) == 0xC0) break;
					sof++;
				}
				if (sof >= bytes.length - 9) throw new AssertionError("JPEG SOF missing");
				bytes[sof + 5] = (byte) 0xC3; bytes[sof + 6] = 0x50;
				bytes[sof + 7] = (byte) 0xC3; bytes[sof + 8] = 0x50;
			}
			try {
				try (NativeImage ignored = ReaderImageCache.decode(bytes)) {
					throw new AssertionError("Oversized " + format + " accepted");
				}
			} catch (IOException expected) {
				if (!expected.getMessage().contains("dimensions")) throw new AssertionError("Not rejected by dimension check", expected);
			}
		}
		try {
			ReaderImageCache.decode(new byte[] { 1, 2, 3 });
			throw new AssertionError("Invalid image accepted");
		} catch (IOException expected) {
		}
	}

	private static void writeInt(byte[] bytes, int offset, int value) {
		for (int i = 0; i < 4; i++) bytes[offset + i] = (byte) (value >>> (24 - 8 * i));
	}
}