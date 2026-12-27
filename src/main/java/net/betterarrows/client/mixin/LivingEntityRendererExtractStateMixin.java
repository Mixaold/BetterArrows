package net.betterarrows.client.mixin;

import net.betterarrows.BetterArrowsMod;
import net.betterarrows.client.LevelRenderTracker;
import net.betterarrows.client.StuckArrowClientCache;
import net.betterarrows.client.state.StuckArrowsAccess;
import net.betterarrows.config.BetterArrowsConfig;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
//? if >=1.21.3 {
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
//? } else {
/*import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
*///? }
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collections;

@Mixin(LivingEntityRenderer.class)
//? if >=1.21.3 {
public abstract class LivingEntityRendererExtractStateMixin<T extends LivingEntity, S extends LivingEntityRenderState> {
	@Inject(
			method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
			at = @At("HEAD"))
	private void betterArrows$extractRenderState(T entity, S state, float partialTick, CallbackInfo ci) {
		StuckArrowsAccess access = (StuckArrowsAccess) state;
//? } else {
/*public abstract class LivingEntityRendererExtractStateMixin<T extends LivingEntity> {
	@Inject(
			method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
			at = @At("HEAD"))
	private void betterArrows$extractRenderState(T entity, float entityYaw, float partialTick, PoseStack poseStack,
			MultiBufferSource buffers, int light, CallbackInfo ci) {
		StuckArrowsAccess access = (StuckArrowsAccess) entity;
*///? }
		access.betterArrows$setRenderPass(LevelRenderTracker.nextRenderPass());
		if (!BetterArrowsConfig.get().stuckArrows.enabled) {
			access.betterArrows$setStuckArrows(Collections.emptyList());
			return;
		}
		try {
			access.betterArrows$setStuckArrows(
					StuckArrowClientCache.getForRender(entity.getId(), entity.getArrowCount()));
		} catch (Exception e) {
			access.betterArrows$setStuckArrows(Collections.emptyList());
			BetterArrowsMod.logOnce("Failed to collect stuck arrows for rendering", e);
		}
	}
}
