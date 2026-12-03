package io.github.devy4304.ereader.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.devy4304.ereader.MinecraftEreader;
import io.github.devy4304.ereader.client.MinecraftEreaderClient;
import io.github.devy4304.ereader.client.ReaderStyle;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {
	@Shadow public abstract void renderItem(LivingEntity entity, ItemStack stack, ItemDisplayContext context, PoseStack pose, SubmitNodeCollector collector, int light);

	@Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true)
	private void ereader$raised(AbstractClientPlayer player, float partialTick, float pitch, InteractionHand hand, float swing, ItemStack stack, float equip, PoseStack pose, SubmitNodeCollector collector, int light, CallbackInfo ci) {
		if (MinecraftEreaderClient.raisedHand != hand || !stack.is(MinecraftEreader.READER)) return;
		boolean right = (hand == InteractionHand.MAIN_HAND) == (player.getMainArm() == HumanoidArm.RIGHT);
		pose.pushPose();
		float closenessOffset = (ReaderStyle.closeness() - 50) / 200.0f;
		pose.translate(hand == InteractionHand.OFF_HAND ? -0.42f : 0.0f, -0.05f, (hand == InteractionHand.OFF_HAND ? -1.10f : -0.95f) + closenessOffset);
		renderItem(player, stack, right ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND, pose, collector, light);
		pose.popPose();
		ci.cancel();
	}
}