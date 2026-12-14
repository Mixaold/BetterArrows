package net.betterarrows.client;

import net.betterarrows.BetterArrowsMod;
import net.betterarrows.client.render.StuckArrowRenderLayer;
import net.betterarrows.network.ArrowStuckPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
//? if >=26.1 {
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
//? } else {
/*import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
*///? }
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
//? if >=1.21.3 {
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
//? }
import net.minecraft.world.entity.LivingEntity;
//? if >=1.21.11 {
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
//? } else {
/*import net.minecraft.world.entity.projectile.AbstractArrow;
*///? }

public class BetterArrowsModClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		//? if >=26.1 {
		LivingEntityRenderLayerRegistrationCallback.EVENT.register((entityType, entityRenderer, registrationHelper, context) ->
				registerStuckArrowLayer(entityRenderer, registrationHelper, context));
		//? } else {
		/*// The same callback under its pre-26.x name: every 1.21.x Fabric API floor (0.102.0 ...
		// 0.141.6, javap) calls it LivingEntityFeatureRendererRegistrationCallback, after Yarn's
		// "feature renderer"; same event, same four arguments.
		LivingEntityFeatureRendererRegistrationCallback.EVENT.register((entityType, entityRenderer, registrationHelper, context) ->
				registerStuckArrowLayer(entityRenderer, registrationHelper, context));
		*///? }

		ClientPlayNetworking.registerGlobalReceiver(ArrowStuckPayload.TYPE, (payload, context) ->
				context.client().execute(() -> {
					try {
						StuckArrowClientCache.onArrowStuck(payload);
					} catch (Exception e) {
						BetterArrowsMod.logOnce("Failed to accept a stuck-arrow packet", e);
					}
				}));

		// NOT hooked to the arrow ENTITY's own unload: vanilla discards that entity almost
		// immediately after it sticks (that's how it implements "stuck" at all - see
		// AbstractArrowMixin), so treating "arrow entity unloaded" as "the visual decal should
		// disappear" deleted every arrow within a tick of it appearing. Arrows instead age out the
		// way vanilla's own do, by following the target's arrow count down as it decays - see
		// StuckArrowClientCache#getForRender - and the target's unload clears whatever is left.
		ClientEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
			if (entity instanceof LivingEntity) {
				StuckArrowClientCache.remove(entity.getId());
				ClientArrowFallback.onLivingUnload(entity.getId());
			} else if (entity instanceof AbstractArrow arrow) {
				ClientArrowFallback.onArrowUnload(arrow);
			}
		});

		ClientTickEvents.END_CLIENT_TICK.register(ClientArrowFallback::onClientTick);
		BetterArrowsMod.clientBlockImpactHandler = ClientArrowFallback::onClientBlockImpact;

		// A plain disconnect doesn't necessarily unload every entity individually (the whole
		// ClientLevel can just be dropped at once), so without this, stale entries could survive
		// into the next world/server, where entity ids get reused starting low again - showing
		// "ghost" arrows on unrelated mobs that were never actually shot there.
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			StuckArrowClientCache.clear();
			ClientArrowFallback.clear();
		});

		BetterArrowsMod.LOGGER.info("Better Arrows client initialized");
	}

	//? if >=26.1 {
	// LivingEntityRenderer<?, ?, ?> arrives wildcard-captured; a generic helper method lets us
	// recover a single consistent (S, M) pair to construct our layer against, via an unchecked
	// cast - the same pattern needed anywhere a generic RenderLayer is attached across all mobs.
	private static <S extends LivingEntityRenderState, M extends EntityModel<S>> void registerStuckArrowLayer(
			LivingEntityRenderer<?, ?, ?> entityRenderer,
			LivingEntityRenderLayerRegistrationCallback.RegistrationHelper registrationHelper,
			EntityRendererProvider.Context context) {
		@SuppressWarnings("unchecked")
		RenderLayerParent<S, M> renderer = (RenderLayerParent<S, M>) entityRenderer;
		registrationHelper.register(new StuckArrowRenderLayer<>(renderer, context));
	}
	//? } elif >=1.21.3 {
	/*// Same as on 26.2, under the callback's pre-26.x name.
	private static <S extends LivingEntityRenderState, M extends EntityModel<S>> void registerStuckArrowLayer(
			LivingEntityRenderer<?, ?, ?> entityRenderer,
			LivingEntityFeatureRendererRegistrationCallback.RegistrationHelper registrationHelper,
			EntityRendererProvider.Context context) {
		@SuppressWarnings("unchecked")
		RenderLayerParent<S, M> renderer = (RenderLayerParent<S, M>) entityRenderer;
		registrationHelper.register(new StuckArrowRenderLayer<>(renderer, context));
	}
	*///? } else {
	/*// 1.21.1: no render state yet, so the renderer is LivingEntityRenderer<T, M> on the live entity
	// type (two type arguments) and the layer is built against a (T, M) pair instead - same
	// wildcard-capture pattern otherwise.
	private static <T extends LivingEntity, M extends EntityModel<T>> void registerStuckArrowLayer(
			LivingEntityRenderer<?, ?> entityRenderer,
			LivingEntityFeatureRendererRegistrationCallback.RegistrationHelper registrationHelper,
			EntityRendererProvider.Context context) {
		@SuppressWarnings("unchecked")
		RenderLayerParent<T, M> renderer = (RenderLayerParent<T, M>) entityRenderer;
		registrationHelper.register(new StuckArrowRenderLayer<>(renderer, context));
	}
	*///? }
}
