package io.github.devy4304.ereader.client.mixin;

import io.github.devy4304.ereader.client.ReaderFonts;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.repository.RepositorySource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.io.File;
import java.util.Arrays;

@Mixin(Minecraft.class)
public abstract class MinecraftFontPackMixin {
	@Shadow @Final public File gameDirectory;

	@ModifyArg(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/packs/repository/PackRepository;<init>([Lnet/minecraft/server/packs/repository/RepositorySource;)V"))
	private RepositorySource[] ereader$addFontPack(RepositorySource[] sources) {
		RepositorySource[] result = Arrays.copyOf(sources, sources.length + 1);
		result[sources.length] = ReaderFonts.packSource(gameDirectory.toPath());
		return result;
	}
}