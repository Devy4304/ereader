package io.github.devy4304.ereader.client;

import io.github.devy4304.ereader.MinecraftEreader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackCompatibility;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.repository.RepositorySource;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.world.flag.FeatureFlags;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;

public final class ReaderFonts {
	private static final String NAMESPACE = "ereader";
	private static final String PREFIX = "custom_fonts/";
	private static volatile List<FontFile> loadedFonts = List.of();

	private ReaderFonts() {
	}

	public record FontFile(String name, Identifier id) {
	}

	public static List<FontFile> loadedFonts() {
		return loadedFonts;
	}

	public static Path directory(Path gameDirectory) {
		return gameDirectory.resolve("ereader").resolve("fonts");
	}

	public static List<FontFile> discover(Path gameDirectory) throws IOException {
		Path directory = directory(gameDirectory);
		Files.createDirectories(directory);
		try (var files = Files.list(directory)) {
			return files.filter(path -> Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS))
					.filter(path -> path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".ttf"))
					.sorted(Comparator.comparing(path -> path.getFileName().toString()))
					.map(path -> new FontFile(path.getFileName().toString(), fontId(path.getFileName().toString())))
					.toList();
		}
	}

	public static Identifier fontId(String fileName) {
		try {
			byte[] hash = MessageDigest.getInstance("SHA-256").digest(fileName.getBytes(StandardCharsets.UTF_8));
			return Identifier.fromNamespaceAndPath(NAMESPACE, PREFIX + HexFormat.of().formatHex(hash));
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException("SHA-256 unavailable", e);
		}
	}


	public static CompletableFuture<Void> refresh(Minecraft client) {
		return client.reloadResourcePacks();
	}

	public static RepositorySource packSource(Path gameDirectory) {
		Path root = gameDirectory.toAbsolutePath().normalize();
		return consumer -> {
			PackLocationInfo location = new PackLocationInfo("ereader_folder_fonts", Component.literal("E-reader folder fonts"), PackSource.BUILT_IN, Optional.empty());
			Pack.ResourcesSupplier supplier = new Pack.ResourcesSupplier() {
				@Override
				public PackResources openPrimary(PackLocationInfo info) {
					return new FontPack(info, root);
				}

				@Override
				public PackResources openFull(PackLocationInfo info, Pack.Metadata metadata) {
					FontPack pack = new FontPack(info, root);
					loadedFonts = pack.fonts;
					return pack;
				}
			};
			consumer.accept(new Pack(location, supplier,
					new Pack.Metadata(Component.literal("Fonts from ereader/fonts"), PackCompatibility.COMPATIBLE, FeatureFlags.VANILLA_SET, List.of()),
					new PackSelectionConfig(true, Pack.Position.TOP, true)));
		};
	}

	private static final class FontPack implements PackResources {
		private final PackLocationInfo location;
		private final Map<Identifier, IoSupplier<InputStream>> resources = new TreeMap<>(Comparator.comparing(Identifier::toString));
		private List<FontFile> fonts = List.of();

		private FontPack(PackLocationInfo location, Path gameDirectory) {
			this.location = location;
			try {
				fonts = discover(gameDirectory);
				for (FontFile font : fonts) {
					Path file = directory(gameDirectory).resolve(font.name());
					addFont(font.id(), () -> Files.newInputStream(file));
				}
			} catch (IOException | SecurityException e) {
				MinecraftEreader.LOGGER.warn("Could not discover reader fonts", e);
			}
		}

		private void addFont(Identifier id, IoSupplier<InputStream> supplier) {
			String path = id.getPath();
			Identifier definition = Identifier.fromNamespaceAndPath(NAMESPACE, "font/" + path + ".json");
			Identifier binary = Identifier.fromNamespaceAndPath(NAMESPACE, "font/" + path + ".ttf");
			byte[] json = ("{\"providers\":[{\"type\":\"ttf\",\"file\":\"ereader:" + path + ".ttf\",\"oversample\":4},{\"type\":\"reference\",\"id\":\"minecraft:default\"}]}").getBytes(StandardCharsets.UTF_8);
			resources.put(definition, () -> new ByteArrayInputStream(json));
			resources.put(binary, supplier);
		}

		@Override
		public IoSupplier<InputStream> getRootResource(String... paths) {
			return null;
		}

		@Override
		public IoSupplier<InputStream> getResource(PackType type, Identifier id) {
			return type == PackType.CLIENT_RESOURCES ? resources.get(id) : null;
		}

		@Override
		public void listResources(PackType type, String namespace, String prefix, ResourceOutput output) {
			if (type != PackType.CLIENT_RESOURCES || !NAMESPACE.equals(namespace)) return;
			resources.forEach((id, supplier) -> {
				if (prefix.isEmpty() || id.getPath().startsWith(prefix + "/")) output.accept(id, supplier);
			});
		}

		@Override
		public Set<String> getNamespaces(PackType type) {
			return type == PackType.CLIENT_RESOURCES ? Set.of(NAMESPACE) : Set.of();
		}

		@Override
		public <T> T getMetadataSection(MetadataSectionType<T> type) {
			return null;
		}

		@Override
		public PackLocationInfo location() {
			return location;
		}

		@Override
		public void close() {
		}
	}
}