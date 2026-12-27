package net.betterarrows.forge116.mixin;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.betterarrows.config.BetterArrowsConfig;
import net.betterarrows.forge116.client.StuckArrowClient116;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.client.renderer.entity.IEntityRenderer;
import net.minecraft.client.renderer.entity.LivingRenderer;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.client.renderer.entity.model.EntityModel;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collections;

@Mixin(LivingRenderer.class)
public abstract class LivingRenderer116Mixin<T extends LivingEntity, M extends EntityModel<T>> {
	@Shadow
	public abstract boolean addLayer(LayerRenderer<T, M> layer);

	@SuppressWarnings("unchecked")
	@Inject(method = "<init>", at = @At("TAIL"))
	private void betterArrows$attachLayer(EntityRendererManager dispatcher, M model, float shadowRadius, CallbackInfo ci) {
		this.addLayer(new StuckArrowClient116.StuckArrowLayer116<>((IEntityRenderer<T, M>) (Object) this, dispatcher));
	}

	@Inject(method = "render(Lnet/minecraft/entity/LivingEntity;FFLcom/mojang/blaze3d/matrix/MatrixStack;Lnet/minecraft/client/renderer/IRenderTypeBuffer;I)V", at = @At("HEAD"))
	private void betterArrows$collect(T entity, float entityYaw, float pt, MatrixStack ps, IRenderTypeBuffer buffers, int light, CallbackInfo ci) {
		StuckArrowClient116.RenderAccess access = (StuckArrowClient116.RenderAccess) entity;
		access.betterArrows$setRenderPass(StuckArrowClient116.nextRenderPass());
		if (!BetterArrowsConfig.get().stuckArrows.enabled) {
			access.betterArrows$setStuckArrows(Collections.emptyList());
			return;
		}
		access.betterArrows$setStuckArrows(StuckArrowClient116.getForRender(entity.getId(), entity.getArrowCount()));
	}
}
