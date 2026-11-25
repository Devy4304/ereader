package io.github.devy4304.ereader.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.devy4304.ereader.MinecraftEreader;
import io.github.devy4304.ereader.client.MinecraftEreaderClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ItemInHandRenderer.class, priority = 1100)
public abstract class RaisedReaderHandsMixin {
	@Shadow private void renderMapHand(PoseStack pose, SubmitNodeCollector collector, int light, HumanoidArm arm) { }

	@Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true)
	private void ereader$hideEmptyOtherHand(AbstractClientPlayer player, float partialTick, float pitch, InteractionHand hand, float swing, ItemStack stack, float equip, PoseStack pose, SubmitNodeCollector collector, int light, CallbackInfo ci) {
		InteractionHand raised = MinecraftEreaderClient.raisedHand;
		if (raised != null && hand != raised && stack.isEmpty() && player.getItemInHand(raised).is(MinecraftEreader.READER)) ci.cancel();
	}

	@Inject(method = "renderItem", at = @At("HEAD"))
	private void ereader$renderHands(LivingEntity entity, ItemStack stack, ItemDisplayContext context, PoseStack pose, SubmitNodeCollector collector, int light, CallbackInfo ci) {
		InteractionHand raised = MinecraftEreaderClient.raisedHand;
		if (raised == null || entity != Minecraft.getInstance().player || entity.isInvisible() || !stack.is(MinecraftEreader.READER)) return;
		AbstractClientPlayer player = (AbstractClientPlayer) entity;
		HumanoidArm arm = raised == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
		if (context != (arm == HumanoidArm.RIGHT ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND)) return;
		InteractionHand other = raised == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
		pose.pushPose();
		pose.mulPose(Axis.YP.rotationDegrees(90.0f));
		renderMapHand(pose, collector, light, arm);
		if (raised == InteractionHand.MAIN_HAND && player.getItemInHand(other).isEmpty()) renderMapHand(pose, collector, light, arm.getOpposite());
		pose.popPose();
	}
}