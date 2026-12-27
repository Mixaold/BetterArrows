package net.betterarrows;

//? if fabric {
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
//? }
//? if fabric && >=1.21 {
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
//? }
//? if fabric && <1.18.2 {
/*import net.fabricmc.fabric.api.tag.TagRegistry;
import net.minecraft.tags.Tag;
*///? }
//? if forge {
/*import net.betterarrows.client.BetterArrowsModClient;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
*///? }
//? if forge && >=1.21 {
/*import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
*///? }
//? if forge && <1.21.6 {
/*import net.minecraftforge.common.MinecraftForge;
*///? }
//? if neoforge {
/*import net.betterarrows.client.BetterArrowsModClient;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
*///? }
//? if neoforge && >=1.21 {
/*import net.neoforged.fml.ModContainer;
*///? }
import net.betterarrows.compat.Compat;
import net.betterarrows.config.BetterArrowsConfig;
import net.betterarrows.network.ArrowStuckPayload;
import net.betterarrows.network.BetterArrowsNetwork;
//? if >=1.20.1 {
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
//? } else if >=1.18.2 {
/*import net.minecraft.core.Registry;
import net.minecraft.tags.TagKey;
*///? }
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

//? if forge || neoforge {
/*@Mod(BetterArrowsMod.MOD_ID)
public class BetterArrowsMod {
*///? } else {
public class BetterArrowsMod implements ModInitializer {
//? }
	public static final String MOD_ID = "betterarrows";

	public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

	/**
	 * Upper bound on how many stuck-arrow records a single entity keeps, on both sides.
	 */
	public static final int MAX_STUCK_ARROWS = 32;

	//? if fabric && >=1.21 {
	/**
	 * Persistent (NBT-backed) per-entity backlog of stuck-arrow hits on Fabric 1.21+.
	 */
	public static final AttachmentType<List<StuckArrowRecord>> STUCK_ARROWS = AttachmentRegistry.createPersistent(
			Compat.id(MOD_ID, "stuck_arrows"), StuckArrowRecord.CODEC.listOf());
	//? }

	//? if >=1.20.1 {
	public static final TagKey<Block> NO_IMPACT_SOUND = TagKey.create(
			Registries.BLOCK, Compat.id(MOD_ID, "no_impact_sound"));
	public static final TagKey<Block> ARROWS_SLIDE_ON = TagKey.create(
			Registries.BLOCK, Compat.id(MOD_ID, "arrows_slide_on"));
	//? } else if >=1.18.2 {
	/*public static final TagKey<Block> NO_IMPACT_SOUND = TagKey.create(
			Registry.BLOCK_REGISTRY, Compat.id(MOD_ID, "no_impact_sound"));
	public static final TagKey<Block> ARROWS_SLIDE_ON = TagKey.create(
			Registry.BLOCK_REGISTRY, Compat.id(MOD_ID, "arrows_slide_on"));
	*///? } else if fabric {
	/*public static final Tag<Block> NO_IMPACT_SOUND = TagRegistry.block(Compat.id(MOD_ID, "no_impact_sound"));
	public static final Tag<Block> ARROWS_SLIDE_ON = TagRegistry.block(Compat.id(MOD_ID, "arrows_slide_on"));
	*///? }

	@FunctionalInterface
	public interface ClientBlockImpactHandler {
		void onClientBlockImpact(BlockState state, BlockHitResult hitResult);
	}

	public static volatile ClientBlockImpactHandler clientBlockImpactHandler;

	private static final Set<String> LOGGED_ONCE = ConcurrentHashMap.newKeySet();

	public static void logOnce(String message, Throwable error) {
		if (LOGGED_ONCE.add(message)) {
			LOGGER.error("[{}] {} (further occurrences suppressed)", MOD_ID, message, error);
		}
	}

	//? if fabric {
	@Override
	public void onInitialize() {
		BetterArrowsConfig.load();
		BetterArrowsNetwork.initCommon();
		EntityTrackingEvents.START_TRACKING.register(BetterArrowsMod::onStartTracking);
		LOGGER.info("Better Arrows initialized");
	}
	//? } else if forge && >=1.21.6 {
	/*public BetterArrowsMod(FMLJavaModLoadingContext context) {
		BetterArrowsConfig.load();
		BetterArrowsNetwork.initCommon();
		PlayerEvent.StartTracking.BUS.addListener(event -> {
			if (event.getEntity() instanceof ServerPlayer) {
				onStartTracking(event.getTarget(), (ServerPlayer) event.getEntity());
			}
		});
		if (FMLEnvironment.dist == Dist.CLIENT) {
			BetterArrowsModClient.initForge(context);
		}
		LOGGER.info("Better Arrows initialized (Forge)");
	}
	*///? } else if forge && >=1.21 {
	/*public BetterArrowsMod(FMLJavaModLoadingContext context) {
		BetterArrowsConfig.load();
		BetterArrowsNetwork.initCommon();
		MinecraftForge.EVENT_BUS.addListener((PlayerEvent.StartTracking event) -> {
			if (event.getEntity() instanceof ServerPlayer) {
				onStartTracking(event.getTarget(), (ServerPlayer) event.getEntity());
			}
		});
		if (FMLEnvironment.dist == Dist.CLIENT) {
			BetterArrowsModClient.initForge(context);
		}
		LOGGER.info("Better Arrows initialized (Forge)");
	}
	*///? } else if forge && >=1.19.2 {
	/*public BetterArrowsMod() {
		BetterArrowsConfig.load();
		BetterArrowsNetwork.initCommon();
		MinecraftForge.EVENT_BUS.addListener((PlayerEvent.StartTracking event) -> {
			if (event.getEntity() instanceof ServerPlayer) {
				onStartTracking(event.getTarget(), (ServerPlayer) event.getEntity());
			}
		});
		if (FMLEnvironment.dist == Dist.CLIENT) {
			BetterArrowsModClient.initForgeLegacy();
		}
		LOGGER.info("Better Arrows initialized (Forge)");
	}
	*///? } else if forge {
	/*public BetterArrowsMod() {
		BetterArrowsConfig.load();
		BetterArrowsNetwork.initCommon();
		MinecraftForge.EVENT_BUS.addListener((PlayerEvent.StartTracking event) -> {
			if (event.getPlayer() instanceof ServerPlayer) {
				onStartTracking(event.getTarget(), (ServerPlayer) event.getPlayer());
			}
		});
		if (FMLEnvironment.dist == Dist.CLIENT) {
			BetterArrowsModClient.initForgeLegacy();
		}
		LOGGER.info("Better Arrows initialized (Forge)");
	}
	*///? } else if neoforge && >=1.21.9 {
	/*public BetterArrowsMod(IEventBus modBus, ModContainer modContainer) {
		BetterArrowsConfig.load();
		modBus.addListener(BetterArrowsNetwork::onRegisterPayloads);
		NeoForge.EVENT_BUS.addListener((PlayerEvent.StartTracking event) -> {
			if (event.getEntity() instanceof ServerPlayer) {
				onStartTracking(event.getTarget(), (ServerPlayer) event.getEntity());
			}
		});
		if (FMLEnvironment.getDist() == Dist.CLIENT) {
			BetterArrowsModClient.initNeoForge(modBus, modContainer);
		}
		LOGGER.info("Better Arrows initialized (NeoForge)");
	}
	*///? } else if neoforge && >=1.21 {
	/*public BetterArrowsMod(IEventBus modBus, ModContainer modContainer) {
		BetterArrowsConfig.load();
		modBus.addListener(BetterArrowsNetwork::onRegisterPayloads);
		NeoForge.EVENT_BUS.addListener((PlayerEvent.StartTracking event) -> {
			if (event.getEntity() instanceof ServerPlayer) {
				onStartTracking(event.getTarget(), (ServerPlayer) event.getEntity());
			}
		});
		if (FMLEnvironment.dist == Dist.CLIENT) {
			BetterArrowsModClient.initNeoForge(modBus, modContainer);
		}
		LOGGER.info("Better Arrows initialized (NeoForge)");
	}
	*///? } else if neoforge {
	/*public BetterArrowsMod(IEventBus modBus) {
		BetterArrowsConfig.load();
		modBus.addListener(BetterArrowsNetwork::onRegisterPayloads);
		NeoForge.EVENT_BUS.addListener((PlayerEvent.StartTracking event) -> {
			if (event.getEntity() instanceof ServerPlayer) {
				onStartTracking(event.getTarget(), (ServerPlayer) event.getEntity());
			}
		});
		if (FMLEnvironment.dist == Dist.CLIENT) {
			BetterArrowsModClient.initNeoForgeLegacy();
		}
		LOGGER.info("Better Arrows initialized (NeoForge)");
	}
	*///? }

	public static void onStartTracking(Entity entity, ServerPlayer player) {
		if (!(entity instanceof LivingEntity)) {
			return;
		}
		LivingEntity target = (LivingEntity) entity;
		List<StuckArrowRecord> records = StuckArrowStorage.get(target);
		if (records.isEmpty()) {
			return;
		}
		if (target.getArrowCount() < records.size()) {
			target.setArrowCount(records.size());
		}
		for (StuckArrowRecord record : records) {
			BetterArrowsNetwork.sendToPlayer(player, new ArrowStuckPayload(
					record.hitId(), target.getId(), record.hitOffset(), record.direction(), record.hitBodyYaw()));
		}
	}
}
