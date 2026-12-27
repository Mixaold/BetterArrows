package net.betterarrows;

//? if >=1.21 {
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
//? }
import net.minecraft.world.phys.Vec3;

/**
 * Server-side memory of one arrow having stuck in a living entity, kept in persistent entity
 * storage so it can be replayed to any player who starts tracking the entity after the hit.
 *
 * <p>{@code hitOffset} is stored RELATIVE to the target's own position at the moment of impact.
 * {@code hitId} is a per-hit unique id so saved records never collide with reused entity ids.
 */
public final class StuckArrowRecord {
	//? if >=1.21 {
	public static final Codec<StuckArrowRecord> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.LONG.fieldOf("hitId").forGetter(StuckArrowRecord::hitId),
			Vec3.CODEC.fieldOf("hitOffset").forGetter(StuckArrowRecord::hitOffset),
			Vec3.CODEC.fieldOf("direction").forGetter(StuckArrowRecord::direction),
			Codec.FLOAT.fieldOf("hitBodyYaw").forGetter(StuckArrowRecord::hitBodyYaw)
	).apply(instance, StuckArrowRecord::new));
	//? }

	private final long hitId;
	private final Vec3 hitOffset;
	private final Vec3 direction;
	private final float hitBodyYaw;

	public StuckArrowRecord(long hitId, Vec3 hitOffset, Vec3 direction, float hitBodyYaw) {
		this.hitId = hitId;
		this.hitOffset = hitOffset;
		this.direction = direction;
		this.hitBodyYaw = hitBodyYaw;
	}

	public long hitId() {
		return this.hitId;
	}

	public Vec3 hitOffset() {
		return this.hitOffset;
	}

	public Vec3 direction() {
		return this.direction;
	}

	public float hitBodyYaw() {
		return this.hitBodyYaw;
	}
}
