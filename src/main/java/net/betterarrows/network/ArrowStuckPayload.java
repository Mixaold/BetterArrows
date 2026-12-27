package net.betterarrows.network;

import net.betterarrows.BetterArrowsMod;
import net.betterarrows.compat.Compat;
import net.minecraft.network.FriendlyByteBuf;
//? if (fabric || neoforge) && >=1.21 {
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
//? } else if neoforge {
/*import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
*///? }
//? if >=1.21.11 {
import net.minecraft.resources.Identifier;
//? } else {
/*import net.minecraft.resources.ResourceLocation;
*///? }
import net.minecraft.world.phys.Vec3;

/**
 * One-shot server-to-client packet fired the instant an arrow sticks in a living entity.
 */
//? if (fabric && >=1.21) || neoforge {
public final class ArrowStuckPayload implements CustomPacketPayload {
//? } else {
/*public final class ArrowStuckPayload {
*///? }
	//? if >=1.21.11 {
	public static final Identifier ID = Compat.id(BetterArrowsMod.MOD_ID, "arrow_stuck");
	//? } else {
	/*public static final ResourceLocation ID = Compat.id(BetterArrowsMod.MOD_ID, "arrow_stuck");
	*///? }

	//? if (fabric || neoforge) && >=1.21 {
	public static final Type<ArrowStuckPayload> TYPE = new Type<>(ID);

	private static final StreamCodec<RegistryFriendlyByteBuf, Vec3> VEC3_STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.DOUBLE, (Vec3 v) -> v.x,
			ByteBufCodecs.DOUBLE, (Vec3 v) -> v.y,
			ByteBufCodecs.DOUBLE, (Vec3 v) -> v.z,
			Vec3::new);

	public static final StreamCodec<RegistryFriendlyByteBuf, ArrowStuckPayload> STREAM_CODEC = StreamCodec.composite(
			Compat.LONG, ArrowStuckPayload::hitId,
			ByteBufCodecs.VAR_INT, ArrowStuckPayload::targetEntityId,
			VEC3_STREAM_CODEC, ArrowStuckPayload::hitOffset,
			VEC3_STREAM_CODEC, ArrowStuckPayload::hitDirection,
			ByteBufCodecs.FLOAT, ArrowStuckPayload::hitBodyYaw,
			ArrowStuckPayload::new);
	//? }

	private final long hitId;
	private final int targetEntityId;
	private final Vec3 hitOffset;
	private final Vec3 hitDirection;
	private final float hitBodyYaw;

	public ArrowStuckPayload(long hitId, int targetEntityId, Vec3 hitOffset, Vec3 hitDirection, float hitBodyYaw) {
		this.hitId = hitId;
		this.targetEntityId = targetEntityId;
		this.hitOffset = hitOffset;
		this.hitDirection = hitDirection;
		this.hitBodyYaw = hitBodyYaw;
	}

	public long hitId() {
		return this.hitId;
	}

	public int targetEntityId() {
		return this.targetEntityId;
	}

	public Vec3 hitOffset() {
		return this.hitOffset;
	}

	public Vec3 hitDirection() {
		return this.hitDirection;
	}

	public float hitBodyYaw() {
		return this.hitBodyYaw;
	}

	public static void encode(ArrowStuckPayload pkt, FriendlyByteBuf buf) {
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

	public static ArrowStuckPayload decode(FriendlyByteBuf buf) {
		long hitId = buf.readLong();
		int targetEntityId = buf.readVarInt();
		Vec3 hitOffset = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
		Vec3 hitDirection = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
		float hitBodyYaw = buf.readFloat();
		return new ArrowStuckPayload(hitId, targetEntityId, hitOffset, hitDirection, hitBodyYaw);
	}

	//? if (fabric || neoforge) && >=1.21 {
	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
	//? } else if neoforge {
	/*@Override
	public void write(FriendlyByteBuf buf) {
		encode(this, buf);
	}

	@Override
	public ResourceLocation id() {
		return ID;
	}
	*///? }
}
