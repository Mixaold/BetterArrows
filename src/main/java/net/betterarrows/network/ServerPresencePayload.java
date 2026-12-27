package net.betterarrows.network;

import net.betterarrows.BetterArrowsMod;
import net.betterarrows.compat.Compat;
//? if (fabric || neoforge) && >=1.21 {
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
//? }
//? if >=1.21.11 {
import net.minecraft.resources.Identifier;
//? } else {
/*import net.minecraft.resources.ResourceLocation;
*///? }

/**
 * Empty C2S presence marker registered by the server so clients can detect whether the remote
 * server has Better Arrows installed without transmitting any packets.
 */
//? if (fabric || neoforge) && >=1.21.11 {
public enum ServerPresencePayload implements CustomPacketPayload {
	INSTANCE;

	public static final Identifier ID = Compat.id(BetterArrowsMod.MOD_ID, "server_present");
	public static final Type<ServerPresencePayload> TYPE = new Type<>(ID);
	public static final StreamCodec<RegistryFriendlyByteBuf, ServerPresencePayload> STREAM_CODEC =
			StreamCodec.unit(INSTANCE);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
//? } else if (fabric || neoforge) && >=1.21 {
/*public enum ServerPresencePayload implements CustomPacketPayload {
	INSTANCE;

	public static final ResourceLocation ID = Compat.id(BetterArrowsMod.MOD_ID, "server_present");
	public static final Type<ServerPresencePayload> TYPE = new Type<>(ID);
	public static final StreamCodec<RegistryFriendlyByteBuf, ServerPresencePayload> STREAM_CODEC =
			StreamCodec.unit(INSTANCE);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
*///? } else if >=1.21.11 {
/*public final class ServerPresencePayload {
	public static final Identifier ID = Compat.id(BetterArrowsMod.MOD_ID, "server_present");

	private ServerPresencePayload() {
	}
}
*///? } else {
/*public final class ServerPresencePayload {
	public static final ResourceLocation ID = Compat.id(BetterArrowsMod.MOD_ID, "server_present");

	private ServerPresencePayload() {
	}
}
*///? }
