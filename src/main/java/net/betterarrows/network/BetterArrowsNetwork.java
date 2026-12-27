package net.betterarrows.network;

import net.betterarrows.BetterArrowsMod;
import net.betterarrows.compat.Compat;
//? if fabric {
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
//? }
//? if fabric && <1.21 {
/*import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.network.FriendlyByteBuf;
*///? }
//? if forge && >=1.20.4 {
/*import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;
*///? } else if forge {
/*import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
*///? }
//? if neoforge && >=1.21 {
/*import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
*///? } else if neoforge {
/*import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlerEvent;
import net.neoforged.neoforge.network.registration.IPayloadRegistrar;
*///? }
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

import java.util.function.Consumer;

/**
 * Unified networking facade across Fabric (1.16.5-26.4), Forge (1.18.2-26.4), and NeoForge
 * (1.20.4-26.4). All channels are optional so vanilla clients are never disconnected.
 */
public final class BetterArrowsNetwork {
	/**
	 * Registered by {@code BetterArrowsModClient} on the client side only so common/server code
	 * never loads client-only classes on a dedicated server.
	 */
	public static volatile Consumer<ArrowStuckPayload> clientHandler;

	//? if forge && >=1.20.4 {
	/*public static final SimpleChannel CHANNEL = ChannelBuilder
			.named(Compat.id(BetterArrowsMod.MOD_ID, "main"))
			.networkProtocolVersion(1)
			.optional()
			.simpleChannel();
	*///? } else if forge {
	/*public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
			Compat.id(BetterArrowsMod.MOD_ID, "main"),
			() -> "1",
			s -> true,
			s -> true);
	*///? }

	private BetterArrowsNetwork() {
	}

	//? if fabric && >=1.21 {
	public static void initCommon() {
		Compat.playS2C().register(ArrowStuckPayload.TYPE, ArrowStuckPayload.STREAM_CODEC);
		Compat.playC2S().register(ServerPresencePayload.TYPE, ServerPresencePayload.STREAM_CODEC);
		ServerPlayNetworking.registerGlobalReceiver(ServerPresencePayload.TYPE, (payload, context) -> {
			// Presence-only channel: advertised automatically via minecraft:register.
		});
	}
	//? } else if fabric {
	/*public static void initCommon() {
		ServerPlayNetworking.registerGlobalReceiver(ServerPresencePayload.ID,
				(server, player, handler, buf, responseSender) -> {
				});
	}
	*///? } else if forge && >=1.20.4 {
	/*public static void initCommon() {
		CHANNEL.messageBuilder(ArrowStuckPayload.class, 0)
				.encoder(ArrowStuckPayload::encode)
				.decoder(ArrowStuckPayload::decode)
				.consumerMainThread((pkt, ctx) -> dispatchToClient(pkt))
				.add();
	}
	*///? } else if forge && >=1.20.1 {
	/*public static void initCommon() {
		CHANNEL.messageBuilder(ArrowStuckPayload.class, 0, NetworkDirection.PLAY_TO_CLIENT)
				.encoder(ArrowStuckPayload::encode)
				.decoder(ArrowStuckPayload::decode)
				.consumerMainThread((pkt, ctxSup) -> {
					dispatchToClient(pkt);
					ctxSup.get().setPacketHandled(true);
				})
				.add();
	}
	*///? } else if forge {
	/*public static void initCommon() {
		CHANNEL.messageBuilder(ArrowStuckPayload.class, 0, NetworkDirection.PLAY_TO_CLIENT)
				.encoder(ArrowStuckPayload::encode)
				.decoder(ArrowStuckPayload::decode)
				.consumer((pkt, ctxSup) -> {
					ctxSup.get().enqueueWork(() -> dispatchToClient(pkt));
					ctxSup.get().setPacketHandled(true);
				})
				.add();
	}
	*///? } else if neoforge && >=1.21 {
	/*public static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
		PayloadRegistrar registrar = event.registrar("1").optional();
		registrar.playToClient(ArrowStuckPayload.TYPE, ArrowStuckPayload.STREAM_CODEC,
				(payload, context) -> context.enqueueWork(() -> dispatchToClient(payload)));
		registrar.playToServer(ServerPresencePayload.TYPE, ServerPresencePayload.STREAM_CODEC,
				(payload, context) -> {
				});
	}
	*///? } else if neoforge {
	/*public static void onRegisterPayloads(RegisterPayloadHandlerEvent event) {
		IPayloadRegistrar registrar = event.registrar(BetterArrowsMod.MOD_ID).optional();
		registrar.play(ArrowStuckPayload.ID, ArrowStuckPayload::decode,
				(payload, context) -> context.workHandler().execute(() -> dispatchToClient(payload)));
	}
	*///? }

	public static void dispatchToClient(ArrowStuckPayload payload) {
		Consumer<ArrowStuckPayload> handler = clientHandler;
		if (handler != null) {
			try {
				handler.accept(payload);
			} catch (Exception e) {
				BetterArrowsMod.logOnce("Failed to accept a stuck-arrow packet", e);
			}
		}
	}

	public static void sendToPlayer(ServerPlayer player, ArrowStuckPayload payload) {
		//? if fabric && >=1.21 {
		if (ServerPlayNetworking.canSend(player, ArrowStuckPayload.TYPE)) {
			ServerPlayNetworking.send(player, payload);
		}
		//? } else if fabric {
		/*if (ServerPlayNetworking.canSend(player, ArrowStuckPayload.ID)) {
			FriendlyByteBuf buf = PacketByteBufs.create();
			ArrowStuckPayload.encode(payload, buf);
			ServerPlayNetworking.send(player, ArrowStuckPayload.ID, buf);
		}
		*///? } else if forge && >=1.20.4 {
		/*if (CHANNEL.isRemotePresent(player.connection.getConnection())) {
			CHANNEL.send(payload, PacketDistributor.PLAYER.with(player));
		}
		*///? } else if forge {
		/*if (CHANNEL.isRemotePresent(player.connection.connection)) {
			CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), payload);
		}
		*///? } else if neoforge && >=1.21 {
		/*if (player.connection.hasChannel(ArrowStuckPayload.TYPE)) {
			PacketDistributor.sendToPlayer(player, payload);
		}
		*///? } else if neoforge {
		/*if (player.connection.isConnected(ArrowStuckPayload.ID)) {
			PacketDistributor.PLAYER.with(player).send(payload);
		}
		*///? }
	}

	public static void sendToTracking(LivingEntity target, ArrowStuckPayload payload) {
		//? if fabric {
		for (ServerPlayer player : PlayerLookup.tracking(target)) {
			sendToPlayer(player, payload);
		}
		if (target instanceof ServerPlayer) {
			sendToPlayer((ServerPlayer) target, payload);
		}
		//? } else if forge && >=1.20.4 {
		/*CHANNEL.send(payload, PacketDistributor.TRACKING_ENTITY_AND_SELF.with(target));
		*///? } else if forge {
		/*CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> target), payload);
		*///? } else if neoforge && >=1.21 {
		/*PacketDistributor.sendToPlayersTrackingEntityAndSelf(target, payload);
		*///? } else if neoforge {
		/*PacketDistributor.TRACKING_ENTITY_AND_SELF.with(target).send(payload);
		*///? }
	}
}
