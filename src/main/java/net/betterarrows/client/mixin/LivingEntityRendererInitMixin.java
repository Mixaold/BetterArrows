package net.betterarrows.client.mixin;

// Attaches StuckArrowRenderLayer to every LivingEntityRenderer on Forge, NeoForge, and 1.16.5 Fabric.
//? if (!fabric || <1.18.2) && >=1.21.3 {
/*import net.betterarrows.client.render.StuckArrowRenderLayer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererInitMixin<T extends LivingEntity, S extends LivingEntityRenderState, M extends EntityModel<S>> {
	@Shadow
	protected abstract boolean addLayer(RenderLayer<S, M> layer);

	@SuppressWarnings("unchecked")
	@Inject(method = "<init>", at = @At("TAIL"))
	private void betterArrows$attachLayer(EntityRendererProvider.Context context, M model, float shadowRadius, CallbackInfo ci) {
		this.addLayer(new StuckArrowRenderLayer<>((RenderLayerParent<S, M>) (Object) this, context));
	}
}
*///? } else if (!fabric || <1.18.2) && >=1.18.2 {
/*import net.betterarrows.client.render.StuckArrowRenderLayer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererInitMixin<T extends LivingEntity, M extends EntityModel<T>> {
	@Shadow
	protected abstract boolean addLayer(RenderLayer<T, M> layer);

	@SuppressWarnings("unchecked")
	@Inject(method = "<init>", at = @At("TAIL"))
	private void betterArrows$attachLayer(EntityRendererProvider.Context context, M model, float shadowRadius, CallbackInfo ci) {
		this.addLayer(new StuckArrowRenderLayer<>((RenderLayerParent<T, M>) (Object) this, context));
	}
}
*///? } else if !fabric || <1.18.2 {
/*import net.betterarrows.client.render.StuckArrowRenderLayer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererInitMixin<T extends LivingEntity, M extends EntityModel<T>> {
	@Shadow
	protected abstract boolean addLayer(RenderLayer<T, M> layer);

	@SuppressWarnings("unchecked")
	@Inject(method = "<init>", at = @At("TAIL"))
	private void betterArrows$attachLayer(EntityRenderDispatcher dispatcher, M model, float shadowRadius, CallbackInfo ci) {
		this.addLayer(new StuckArrowRenderLayer<>((RenderLayerParent<T, M>) (Object) this, dispatcher));
	}
}
*///? }
