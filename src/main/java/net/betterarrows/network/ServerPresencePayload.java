package net.betterarrows.network;

import net.betterarrows.BetterArrowsMod;
import net.betterarrows.compat.Compat;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
//? if >=1.21.11 {
import net.minecraft.resources.Identifier;
//? } else {
/*import net.minecraft.resources.ResourceLocation;
*///? }

/**
 * Empty C2S presence marker registered by the server so clients can detect via Fabric's
 * {@code ClientPlayNetworking.canSend(TYPE)} whether the remote server has Better Arrows
 * installed (zero packets are ever transmitted). When absent on the server, the client enables
 * its local fallback for stuck-arrow placement and block-impact particles.
 */
public enum ServerPresencePayload implements CustomPacketPayload {
	INSTANCE;

	//? if >=1.21.11 {
	public static final Identifier ID = Compat.id(BetterArrowsMod.MOD_ID, "server_present");
	//? } else {
	/*public static final ResourceLocation ID = Compat.id(BetterArrowsMod.MOD_ID, "server_present");
	*///? }
	public static final Type<ServerPresencePayload> TYPE = new Type<>(ID);
	public static final StreamCodec<RegistryFriendlyByteBuf, ServerPresencePayload> STREAM_CODEC =
			StreamCodec.unit(INSTANCE);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
