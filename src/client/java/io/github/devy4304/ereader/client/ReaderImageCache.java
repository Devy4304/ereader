package io.github.devy4304.ereader.client;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.devy4304.ereader.MinecraftEreader;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.MemoryCacheImageInputStream;

final class ReaderImageCache {
	private static final List<Retired> retired = new ArrayList<>();
	private static final List<Cached> cached = new ArrayList<>();
	private static long tick;
	private static long serial;

	private ReaderImageCache() {
	}

	static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			tick++;
			Iterator<Cached> images = cached.iterator();
			while (images.hasNext()) {
				Cached entry = images.next();
				if (entry.lastUsed + 40 <= tick) {
					if (entry.image != null) retired.add(new Retired(entry.image.id(), tick + 40));
					images.remove();
				}
			}
			Iterator<Retired> iterator = retired.iterator();
			while (iterator.hasNext()) {
				Retired entry = iterator.next();
				if (entry.releaseAt() <= tick) {
					client.getTextureManager().release(entry.id());
					iterator.remove();
				}
			}
		});
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
			for (Cached entry : cached) if (entry.image != null) client.getTextureManager().release(entry.image.id());
			cached.clear();
			for (Retired entry : retired) client.getTextureManager().release(entry.id());
			retired.clear();
		});
	}

	static Image get(byte[] bytes) {
		for (Cached entry : cached) if (Arrays.equals(entry.bytes, bytes)) {
			entry.lastUsed = tick;
			return entry.image;
		}
		Image current = null;
		NativeImage pixels = null;
		DynamicTexture texture = null;
		Identifier id = null;
		boolean registered = false;
		try {
			pixels = decode(bytes);
			for (int y = 0; y < pixels.getHeight(); y++) {
				for (int x = 0; x < pixels.getWidth(); x++) {
					pixels.setPixel(x, y, grayscale(pixels.getPixel(x, y)));
				}
			}
			id = MinecraftEreader.id("reader/image_" + serial++);
			int width = pixels.getWidth();
			int height = pixels.getHeight();
			texture = new DynamicTexture(() -> "reader image", pixels);
			Minecraft.getInstance().getTextureManager().register(id, texture);
			registered = true;
			texture.upload();
			current = new Image(id, width, height);
		} catch (IOException | RuntimeException e) {
			if (registered) Minecraft.getInstance().getTextureManager().release(id);
			else if (texture != null) texture.close();
			else if (pixels != null) pixels.close();
			MinecraftEreader.LOGGER.warn("Could not decode reader image", e);
		}
		cached.add(new Cached(bytes.clone(), current, tick));
		return current;
	}

	static NativeImage decode(byte[] bytes) throws IOException {
		try (MemoryCacheImageInputStream input = new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))) {
			Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
			if (!readers.hasNext()) throw new IOException("Unsupported reader image format");
			ImageReader reader = readers.next();
			try {
				reader.setInput(input, true, true);
				int width = reader.getWidth(0);
				int height = reader.getHeight(0);
				if (width <= 0 || height <= 0 || width > 4096 || height > 4096 || (long) width * height > 16_000_000) {
					throw new IOException("Reader image dimensions exceed safety limit");
				}
			} finally {
				reader.dispose();
			}
		}
		if (bytes.length >= 8 && bytes[0] == (byte) 0x89 && bytes[1] == 0x50 && bytes[2] == 0x4E && bytes[3] == 0x47
				&& bytes[4] == 0x0D && bytes[5] == 0x0A && bytes[6] == 0x1A && bytes[7] == 0x0A) {
			return NativeImage.read(bytes);
		}
		BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
		if (image == null) throw new IOException("Unsupported reader image format");
		NativeImage pixels = new NativeImage(image.getWidth(), image.getHeight(), false);
		try {
			for (int y = 0; y < image.getHeight(); y++) {
				for (int x = 0; x < image.getWidth(); x++) pixels.setPixel(x, y, image.getRGB(x, y));
			}
			return pixels;
		} catch (RuntimeException e) {
			pixels.close();
			throw e;
		}
	}

	static int grayscale(int argb) {
		int red = (argb >>> 16) & 0xFF;
		int green = (argb >>> 8) & 0xFF;
		int blue = argb & 0xFF;
		int gray = (299 * red + 587 * green + 114 * blue + 500) / 1000;
		return (argb & 0xFF000000) | (gray << 16) | (gray << 8) | gray;
	}

	private static final class Cached {
		final byte[] bytes;
		final Image image;
		long lastUsed;
		Cached(byte[] bytes, Image image, long lastUsed) {
			this.bytes = bytes;
			this.image = image;
			this.lastUsed = lastUsed;
		}
	}

	record Image(Identifier id, int width, int height) {
	}

	private record Retired(Identifier id, long releaseAt) {
	}
}