package io.github.devy4304.ereader.client;

import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.PackRepository;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class ReaderFontsStandaloneTest {
	public static void main(String[] args) throws Exception {
		Path root = Files.createTempDirectory(Path.of("build"), "font-test-");
		Path fonts = ReaderFonts.directory(root);
		try {
			Files.createDirectories(fonts);
			Files.writeString(fonts.resolve("A Font.TTF"), "font bytes");
			Files.writeString(fonts.resolve("ignored.otf"), "ignored");
			var found = ReaderFonts.discover(root);
			check(found.size() == 1, "discovery");
			Identifier id = found.getFirst().id();
			check(id.equals(ReaderFonts.fontId("A Font.TTF")), "stable ID");
			check(!id.equals(ReaderFonts.fontId("a font.ttf")), "distinct filenames");
			PackRepository repository = new PackRepository(ReaderFonts.packSource(root));
			repository.reload();
			check(repository.getSelectedPacks().size() == 1, "required pack selected");
			try (PackResources pack = repository.openAllSelected().getFirst()) {
				List<Identifier> resources = new ArrayList<>();
				pack.listResources(PackType.CLIENT_RESOURCES, "ereader", "font", (key, value) -> resources.add(key));
				check(resources.size() == 2, "font resources");
				Identifier json = Identifier.fromNamespaceAndPath("ereader", "font/" + id.getPath() + ".json");
				try (var in = pack.getResource(PackType.CLIENT_RESOURCES, json).get()) {
					String definition = new String(in.readAllBytes(), StandardCharsets.UTF_8);
					check(definition.contains(id.getPath() + ".ttf"), "font definition");
					check(definition.contains("\"type\":\"ttf\"") && definition.contains("\"type\":\"reference\""), "provider type names");
				}
			}
			Files.delete(fonts.resolve("A Font.TTF"));
			try (PackResources pack = repository.openAllSelected().getFirst()) {
				List<Identifier> resources = new ArrayList<>();
				pack.listResources(PackType.CLIENT_RESOURCES, "ereader", "font", (key, value) -> resources.add(key));
				check(resources.isEmpty(), "rescan after deletion");
			}
		} finally {
			Files.deleteIfExists(fonts.resolve("A Font.TTF"));
			Files.deleteIfExists(fonts.resolve("ignored.otf"));
			Files.deleteIfExists(fonts);
			Files.deleteIfExists(root.resolve("ereader"));
			Files.deleteIfExists(root);
		}
	}

	private static void check(boolean value, String message) {
		if (!value) throw new AssertionError(message);
	}
}