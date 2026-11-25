package io.github.devy4304.ereader.client.mixin;

import io.github.devy4304.ereader.MinecraftEreader;
import io.github.devy4304.ereader.client.MinecraftEreaderClient;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public class HudCrosshairMixin {
	@Inject(method = "extractCrosshair", at = @At("HEAD"), cancellable = true)
	private void ereader$hideCrosshair(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) {
		Minecraft client = Minecraft.getInstance();
		if (MinecraftEreaderClient.raisedHand == InteractionHand.MAIN_HAND && client.player != null
				&& client.options.getCameraType().isFirstPerson() && client.player.getMainHandItem().is(MinecraftEreader.READER)) {
			ci.cancel();
		}
	}
}