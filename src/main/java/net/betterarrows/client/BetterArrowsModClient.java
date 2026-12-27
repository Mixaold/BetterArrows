package net.betterarrows.client;

import net.betterarrows.BetterArrowsMod;
import net.betterarrows.client.config.BetterArrowsConfigScreen;
import net.betterarrows.network.ArrowStuckPayload;
import net.betterarrows.network.BetterArrowsNetwork;
//? if fabric {
import net.betterarrows.client.render.StuckArrowRenderLayer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
//? }
//? if fabric && >=1.18.2 {
import net.minecraft.client.renderer.entity.EntityRendererProvider;
//? }
//? if fabric && >=26.1 {
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
//? } else if fabric && >=1.18.2 {
/*import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
*///? }
//? if fabric && >=1.21.3 {
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
//? }
//? if forge {
/*import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
*///? }
//? if forge && >=1.21 {
/*import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
*///? } else if forge && >=1.19.2 {
/*import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.fml.ModLoadingContext;
*///? } else if forge {
/*import net.minecraftforge.client.ConfigGuiHandler;
import net.minecraftforge.fml.ModLoadingContext;
*///? }
//? if forge && >=1.19.2 {
/*import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
*///? } else if forge {
/*import net.minecraftforge.event.entity.EntityLeaveWorldEvent;
*///? }
//? if forge && <1.21.6 {
/*import net.minecraftforge.common.MinecraftForge;
*///? }
//? if neoforge {
/*import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
*///? }
//? if neoforge && >=1.21 {
/*import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
*///? } else if neoforge {
/*import net.neoforged.fml.ModLoadingContext;
import net.neoforged.neoforge.client.ConfigScreenHandler;
import net.neoforged.neoforge.event.TickEvent;
*///? }
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
//? if >=1.21.11 {
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
//? } else {
/*import net.minecraft.world.entity.projectile.AbstractArrow;
*///? }

//? if fabric {
public class BetterArrowsModClient implements ClientModInitializer {
//? } else {
/*public final class BetterArrowsModClient {
*///? }
	private static void onEntityUnload(Entity entity) {
		if (entity instanceof LivingEntity) {
			StuckArrowClientCache.remove(entity.getId());
			ClientArrowFallback.onLivingUnload(entity.getId());
		} else if (entity instanceof AbstractArrow) {
			ClientArrowFallback.onArrowUnload((AbstractArrow) entity);
		}
	}

	private static void onDisconnect() {
		StuckArrowClientCache.clear();
		ClientArrowFallback.clear();
	}

	//? if fabric {
	@Override
	public void onInitializeClient() {
		BetterArrowsNetwork.clientHandler = StuckArrowClientCache::onArrowStuck;
		registerLayerCallback();
		registerClientPackets();

		ClientEntityEvents.ENTITY_UNLOAD.register((entity, level) -> onEntityUnload(entity));
		ClientTickEvents.END_CLIENT_TICK.register(ClientArrowFallback::onClientTick);
		BetterArrowsMod.clientBlockImpactHandler = ClientArrowFallback::onClientBlockImpact;
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> onDisconnect());

		BetterArrowsMod.LOGGER.info("Better Arrows client initialized");
	}
	//? }

	//? if fabric && >=1.21 {
	private static void registerClientPackets() {
		ClientPlayNetworking.registerGlobalReceiver(ArrowStuckPayload.TYPE, (payload, context) ->
				context.client().execute(() -> BetterArrowsNetwork.dispatchToClient(payload)));
	}
	//? } else if fabric {
	/*private static void registerClientPackets() {
		ClientPlayNetworking.registerGlobalReceiver(ArrowStuckPayload.ID, (client, handler, buf, responseSender) -> {
			ArrowStuckPayload payload = ArrowStuckPayload.decode(buf);
			client.execute(() -> BetterArrowsNetwork.dispatchToClient(payload));
		});
	}
	*///? }

	//? if fabric && >=26.1 {
	private static void registerLayerCallback() {
		LivingEntityRenderLayerRegistrationCallback.EVENT.register((entityType, entityRenderer, registrationHelper, context) ->
				registerStuckArrowLayer(entityRenderer, registrationHelper, context));
	}

	private static <S extends LivingEntityRenderState, M extends EntityModel<S>> void registerStuckArrowLayer(
			LivingEntityRenderer<?, ?, ?> entityRenderer,
			LivingEntityRenderLayerRegistrationCallback.RegistrationHelper registrationHelper,
			EntityRendererProvider.Context context) {
		@SuppressWarnings("unchecked")
		RenderLayerParent<S, M> renderer = (RenderLayerParent<S, M>) entityRenderer;
		registrationHelper.register(new StuckArrowRenderLayer<>(renderer, context));
	}
	//? } else if fabric && >=1.21.3 {
	/*private static void registerLayerCallback() {
		LivingEntityFeatureRendererRegistrationCallback.EVENT.register((entityType, entityRenderer, registrationHelper, context) ->
				registerStuckArrowLayer(entityRenderer, registrationHelper, context));
	}

	private static <S extends LivingEntityRenderState, M extends EntityModel<S>> void registerStuckArrowLayer(
			LivingEntityRenderer<?, ?, ?> entityRenderer,
			LivingEntityFeatureRendererRegistrationCallback.RegistrationHelper registrationHelper,
			EntityRendererProvider.Context context) {
		@SuppressWarnings("unchecked")
		RenderLayerParent<S, M> renderer = (RenderLayerParent<S, M>) entityRenderer;
		registrationHelper.register(new StuckArrowRenderLayer<>(renderer, context));
	}
	*///? } else if fabric && >=1.18.2 {
	/*private static void registerLayerCallback() {
		LivingEntityFeatureRendererRegistrationCallback.EVENT.register((entityType, entityRenderer, registrationHelper, context) ->
				registerStuckArrowLayer(entityRenderer, registrationHelper, context));
	}

	private static <T extends LivingEntity, M extends EntityModel<T>> void registerStuckArrowLayer(
			LivingEntityRenderer<?, ?> entityRenderer,
			LivingEntityFeatureRendererRegistrationCallback.RegistrationHelper registrationHelper,
			EntityRendererProvider.Context context) {
		@SuppressWarnings("unchecked")
		RenderLayerParent<T, M> renderer = (RenderLayerParent<T, M>) entityRenderer;
		registrationHelper.register(new StuckArrowRenderLayer<>(renderer, context));
	}
	*///? } else if fabric {
	/*private static void registerLayerCallback() {
		// On 1.16.5 Fabric, LivingEntityRendererInitMixin attaches StuckArrowRenderLayer directly.
	}
	*///? }

	//? if forge && >=1.21.6 {
	/*public static void initForge(FMLJavaModLoadingContext context) {
		BetterArrowsNetwork.clientHandler = StuckArrowClientCache::onArrowStuck;
		BetterArrowsMod.clientBlockImpactHandler = ClientArrowFallback::onClientBlockImpact;
		context.registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
				() -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> BetterArrowsConfigScreen.create(parent)));
		EntityLeaveLevelEvent.BUS.addListener(event -> {
			if (event.getLevel().isClientSide()) {
				onEntityUnload(event.getEntity());
			}
		});
		TickEvent.ClientTickEvent.Post.BUS.addListener(event -> ClientArrowFallback.onClientTick(Minecraft.getInstance()));
		ClientPlayerNetworkEvent.LoggingOut.BUS.addListener(event -> onDisconnect());
	}
	*///? } else if forge && >=1.21 {
	/*public static void initForge(FMLJavaModLoadingContext context) {
		BetterArrowsNetwork.clientHandler = StuckArrowClientCache::onArrowStuck;
		BetterArrowsMod.clientBlockImpactHandler = ClientArrowFallback::onClientBlockImpact;
		context.registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
				() -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> BetterArrowsConfigScreen.create(parent)));
		MinecraftForge.EVENT_BUS.addListener((EntityLeaveLevelEvent event) -> {
			if (event.getLevel().isClientSide()) {
				onEntityUnload(event.getEntity());
			}
		});
		MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent.Post event) ->
				ClientArrowFallback.onClientTick(Minecraft.getInstance()));
		MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> onDisconnect());
	}
	*///? } else if forge && >=1.19.2 {
	/*public static void initForgeLegacy() {
		BetterArrowsNetwork.clientHandler = StuckArrowClientCache::onArrowStuck;
		BetterArrowsMod.clientBlockImpactHandler = ClientArrowFallback::onClientBlockImpact;
		ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
				() -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> BetterArrowsConfigScreen.create(parent)));
		MinecraftForge.EVENT_BUS.addListener((EntityLeaveLevelEvent event) -> {
			if (event.getLevel().isClientSide) {
				onEntityUnload(event.getEntity());
			}
		});
		MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent event) -> {
			if (event.phase == TickEvent.Phase.END) {
				ClientArrowFallback.onClientTick(Minecraft.getInstance());
			}
		});
		MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> onDisconnect());
	}
	*///? } else if forge {
	/*public static void initForgeLegacy() {
		BetterArrowsNetwork.clientHandler = StuckArrowClientCache::onArrowStuck;
		BetterArrowsMod.clientBlockImpactHandler = ClientArrowFallback::onClientBlockImpact;
		ModLoadingContext.get().registerExtensionPoint(ConfigGuiHandler.ConfigGuiFactory.class,
				() -> new ConfigGuiHandler.ConfigGuiFactory((mc, parent) -> BetterArrowsConfigScreen.create(parent)));
		MinecraftForge.EVENT_BUS.addListener((EntityLeaveWorldEvent event) -> {
			if (event.getWorld().isClientSide) {
				onEntityUnload(event.getEntity());
			}
		});
		MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent event) -> {
			if (event.phase == TickEvent.Phase.END) {
				ClientArrowFallback.onClientTick(Minecraft.getInstance());
			}
		});
		MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggedOutEvent event) -> onDisconnect());
	}
	*///? }

	//? if neoforge && >=1.21 {
	/*public static void initNeoForge(IEventBus modBus, ModContainer modContainer) {
		BetterArrowsNetwork.clientHandler = StuckArrowClientCache::onArrowStuck;
		BetterArrowsMod.clientBlockImpactHandler = ClientArrowFallback::onClientBlockImpact;
		modContainer.registerExtensionPoint(IConfigScreenFactory.class,
				(container, parent) -> BetterArrowsConfigScreen.create(parent));
		NeoForge.EVENT_BUS.addListener((EntityLeaveLevelEvent event) -> {
			if (event.getLevel().isClientSide()) {
				onEntityUnload(event.getEntity());
			}
		});
		NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) ->
				ClientArrowFallback.onClientTick(Minecraft.getInstance()));
		NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> onDisconnect());
	}
	*///? } else if neoforge {
	/*public static void initNeoForgeLegacy() {
		BetterArrowsNetwork.clientHandler = StuckArrowClientCache::onArrowStuck;
		BetterArrowsMod.clientBlockImpactHandler = ClientArrowFallback::onClientBlockImpact;
		ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
				() -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> BetterArrowsConfigScreen.create(parent)));
		NeoForge.EVENT_BUS.addListener((EntityLeaveLevelEvent event) -> {
			if (event.getLevel().isClientSide) {
				onEntityUnload(event.getEntity());
			}
		});
		NeoForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent event) -> {
			if (event.phase == TickEvent.Phase.END) {
				ClientArrowFallback.onClientTick(Minecraft.getInstance());
			}
		});
		NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> onDisconnect());
	}
	*///? }
}
