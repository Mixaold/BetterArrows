package net.betterarrows.forge116;

import net.betterarrows.config.BetterArrowsConfig;
import net.betterarrows.forge116.client.StuckArrowClient116;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.PacketBuffer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ITag;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.network.NetworkDirection;
import net.minecraftforge.fml.network.NetworkRegistry;
import net.minecraftforge.fml.network.PacketDistributor;
import net.minecraftforge.fml.network.simple.SimpleChannel;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

@Mod(BetterArrowsForge116.MOD_ID)
public class BetterArrowsForge116 {
	public static final String MOD_ID = "betterarrows";
	public static final Logger LOGGER = LogManager.getLogger(MOD_ID);
	public static final int MAX_STUCK_ARROWS = 32;

	public static final ITag.INamedTag<Block> NO_IMPACT_SOUND = BlockTags.createOptional(new ResourceLocation(MOD_ID, "no_impact_sound"));
	public static final ITag.INamedTag<Block> ARROWS_SLIDE_ON = BlockTags.createOptional(new ResourceLocation(MOD_ID, "arrows_slide_on"));

	public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
			new ResourceLocation(MOD_ID, "main"),
			() -> "1",
			s -> true,
			s -> true);

	@FunctionalInterface
	public interface ClientBlockImpactHandler {
		void onClientBlockImpact(BlockState state, BlockRayTraceResult hitResult);
	}

	public static volatile Consumer<ArrowStuckPacket> clientPacketHandler;
	public static volatile ClientBlockImpactHandler clientBlockImpactHandler;
	private static final Set<String> LOGGED_ONCE = ConcurrentHashMap.newKeySet();

	public static void logOnce(String message, Throwable error) {
		if (LOGGED_ONCE.add(message)) {
			LOGGER.error("[{}] {} (further occurrences suppressed)", MOD_ID, message, error);
		}
	}

	public BetterArrowsForge116() {
		BetterArrowsConfig.load();
		CHANNEL.messageBuilder(ArrowStuckPacket.class, 0, NetworkDirection.PLAY_TO_CLIENT)
				.encoder(ArrowStuckPacket::encode)
				.decoder(ArrowStuckPacket::decode)
				.consumer((pkt, ctxSup) -> {
					ctxSup.get().enqueueWork(() -> {
						Consumer<ArrowStuckPacket> h = clientPacketHandler;
						if (h != null) {
							try {
								h.accept(pkt);
							} catch (Exception e) {
								logOnce("Failed to accept stuck-arrow packet", e);
							}
						}
					});
					ctxSup.get().setPacketHandled(true);
				})
				.add();

		MinecraftForge.EVENT_BUS.addListener((PlayerEvent.StartTracking event) -> {
			if (event.getPlayer() instanceof ServerPlayerEntity && event.getTarget() instanceof LivingEntity) {
				onStartTracking((LivingEntity) event.getTarget(), (ServerPlayerEntity) event.getPlayer());
			}
		});

		if (FMLEnvironment.dist == Dist.CLIENT) {
			StuckArrowClient116.initClient();
		}
		LOGGER.info("Better Arrows initialized (Forge 1.16.5)");
	}

	private static void onStartTracking(LivingEntity target, ServerPlayerEntity player) {
		List<Record> records = getRecords(target);
		if (records.isEmpty()) {
			return;
		}
		if (target.getArrowCount() < records.size()) {
			target.setArrowCount(records.size());
		}
		if (!CHANNEL.isRemotePresent(player.connection.connection)) {
			return;
		}
		for (Record r : records) {
			CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
					new ArrowStuckPacket(r.hitId, target.getId(), r.hitOffset, r.direction, r.hitBodyYaw));
		}
	}

	public static List<Record> getRecords(LivingEntity entity) {
		if (entity instanceof StorageAccess) {
			List<Record> list = ((StorageAccess) entity).betterArrows$getServerRecords();
			return list == null ? Collections.emptyList() : list;
		}
		return Collections.emptyList();
	}

	public static void addRecord(LivingEntity entity, Record record) {
		if (!(entity instanceof StorageAccess)) {
			return;
		}
		List<Record> existing = getRecords(entity);
		int keepFrom = Math.max(0, existing.size() + 1 - MAX_STUCK_ARROWS);
		List<Record> updated = new ArrayList<>(existing.subList(keepFrom, existing.size()));
		updated.add(record);
		((StorageAccess) entity).betterArrows$setServerRecords(Collections.unmodifiableList(updated));
	}

	public static void trimRecords(LivingEntity entity, int count) {
		if (!(entity instanceof StorageAccess)) {
			return;
		}
		List<Record> existing = getRecords(entity);
		if (existing.isEmpty()) {
			return;
		}
		if (count <= 0) {
			((StorageAccess) entity).betterArrows$setServerRecords(Collections.emptyList());
			return;
		}
		if (existing.size() > count) {
			List<Record> trimmed = new ArrayList<>(existing.subList(existing.size() - count, existing.size()));
			((StorageAccess) entity).betterArrows$setServerRecords(Collections.unmodifiableList(trimmed));
		}
	}

	public static void sendToTracking(LivingEntity target, ArrowStuckPacket packet) {
		CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> target), packet);
	}

	public interface StorageAccess {
		List<Record> betterArrows$getServerRecords();
		void betterArrows$setServerRecords(List<Record> records);
	}

	public static final class Record {
		public final long hitId;
		public final Vector3d hitOffset;
		public final Vector3d direction;
		public final float hitBodyYaw;

		public Record(long hitId, Vector3d hitOffset, Vector3d direction, float hitBodyYaw) {
			this.hitId = hitId;
			this.hitOffset = hitOffset;
			this.direction = direction;
			this.hitBodyYaw = hitBodyYaw;
		}
	}

	public static final class ArrowStuckPacket {
		public final long hitId;
		public final int targetEntityId;
		public final Vector3d hitOffset;
		public final Vector3d hitDirection;
		public final float hitBodyYaw;

		public ArrowStuckPacket(long hitId, int targetEntityId, Vector3d hitOffset, Vector3d hitDirection, float hitBodyYaw) {
			this.hitId = hitId;
			this.targetEntityId = targetEntityId;
			this.hitOffset = hitOffset;
			this.hitDirection = hitDirection;
			this.hitBodyYaw = hitBodyYaw;
		}

		public static void encode(ArrowStuckPacket pkt, PacketBuffer buf) {
			buf.writeLong(pkt.hitId);
			buf.writeVarInt(pkt.targetEntityId);
			buf.writeDouble(pkt.hitOffset.x);
			buf.writeDouble(pkt.hitOffset.y);
			buf.writeDouble(pkt.hitOffset.z);
			buf.writeDouble(pkt.hitDirection.x);
			buf.writeDouble(pkt.hitDirection.y);
			buf.writeDouble(pkt.hitDirection.z);
			buf.writeFloat(pkt.hitBodyYaw);
		}

		public static ArrowStuckPacket decode(PacketBuffer buf) {
			long hitId = buf.readLong();
			int targetId = buf.readVarInt();
			Vector3d off = new Vector3d(buf.readDouble(), buf.readDouble(), buf.readDouble());
			Vector3d dir = new Vector3d(buf.readDouble(), buf.readDouble(), buf.readDouble());
			float yaw = buf.readFloat();
			return new ArrowStuckPacket(hitId, targetId, off, dir, yaw);
		}
	}
}
