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

import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Populates the stuck-arrow list added by {@link LivingEntityRenderStateMixin} every time a
 * render state is extracted from a living entity, for every mob (and the player). The cache
 * lookup here is a cheap map read - all the real per-arrow work already happened once, in
 * {@link StuckArrowClientCache#onArrowStuck}, when the hit was first synced.
 *
 * <p>Also stamps the render state with a fresh pass token, which is how the render layer tells
 * "this entity got submitted twice off one extraction" (draw once) from "this entity is being
 * rendered again in a separate pass" (draw again).
 *
 * <p>On 1.21 / 1.21.1 there is no extraction step: the equivalent moment is the start of
 * {@code LivingEntityRenderer#render(LivingEntity, float, float, PoseStack, MultiBufferSource, int)},
 * once per entity per render call, before the model and its layers are drawn - and the list and
 * token go onto the entity itself.
 */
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
			// A client can opt out even on a server that still sends the hits.
			access.betterArrows$setStuckArrows(List.of());
			return;
		}
		try {
			access.betterArrows$setStuckArrows(
					StuckArrowClientCache.getForRender(entity.getId(), entity.getArrowCount()));
		} catch (Exception e) {
			access.betterArrows$setStuckArrows(List.of());
			BetterArrowsMod.logOnce("Failed to collect stuck arrows for rendering", e);
		}
	}
}
