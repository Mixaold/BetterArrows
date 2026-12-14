package net.betterarrows.client;

import net.betterarrows.BetterArrowsMod;
import net.betterarrows.compat.Compat;
import net.betterarrows.config.BetterArrowsConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
//? if >=1.21.11 {
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
//? } else {
/*import net.minecraft.world.entity.projectile.AbstractArrow;
*///? }
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;

/**
 * Client-only fallback for multiplayer servers that do NOT have Better Arrows installed.
 *
 * <p>When the server has Better Arrows (including singleplayer and LAN), {@link
 * StuckArrowClientCache#hasServerMod()} is {@code true} and this fallback stays completely idle so
 * server-authoritative hit points, ricochets, ice sliding, and block particles work untouched with
 * zero duplication.
 *
 * <p>On a vanilla / Paper / unmodded server, the server still replicates every flying
 * {@link AbstractArrow} and updates each target's vanilla {@code arrowCount}. This class watches
 * flying arrows on the client and, the tick a nearby living entity's {@code arrowCount} climbs,
 * matches the increase against the closest recent arrow ray to estimate the wound anchor and
 * flight direction locally. It also spawns local block-crumble particles when a client-side arrow
 * lands on a block.
 */
public final class ClientArrowFallback {
	/** Same pullback server-side {@code AbstractArrowMixin} uses so shaft clearance matches. */
	private static final double ANCHOR_PULLBACK = 0.2;
	/** Keep recently-unloaded arrows briefly because remove-entity and arrowCount packets can arrive a few ticks apart. */
	private static final long UNLOAD_RETENTION_TICKS = 10L;
	/** Drop arrows that stopped moving (landed in blocks) after a few ticks. */
	private static final long IDLE_RETENTION_TICKS = 12L;

	private static final class TrackedArrow {
		Vec3 prevPos;
		Vec3 pos;
		Vec3 velocity;
		long lastActiveTick;
		long unloadedTick = -1L;
		boolean consumed;

		TrackedArrow(Vec3 prevPos, Vec3 pos, Vec3 velocity, long tick) {
			this.prevPos = prevPos;
			this.pos = pos;
			this.velocity = velocity;
			this.lastActiveTick = tick;
		}
	}

	private static final Map<Integer, TrackedArrow> TRACKED_ARROWS = new HashMap<>();
	private static final Map<Integer, Integer> OBSERVED_ARROW_COUNTS = new HashMap<>();
	private static long clientTick;

	private ClientArrowFallback() {
	}

	public static void onClientTick(Minecraft client) {
		ClientLevel level = client.level;
		if (level == null || StuckArrowClientCache.hasServerMod()) {
			if (!TRACKED_ARROWS.isEmpty() || !OBSERVED_ARROW_COUNTS.isEmpty()) {
				clear();
			}
			return;
		}
		if (!BetterArrowsConfig.get().stuckArrows.enabled) {
			return;
		}

		clientTick++;

		try {
			// Pass 1: track all currently flying arrows.
			for (Entity entity : level.entitiesForRendering()) {
				if (entity instanceof AbstractArrow arrow) {
					updateArrow(arrow);
				}
			}

			// Pass 2: detect arrowCount increases on living entities and match against tracked arrows.
			for (Entity entity : level.entitiesForRendering()) {
				if (entity instanceof LivingEntity living) {
					int id = living.getId();
					int currentCount = living.getArrowCount();
					Integer previousCount = OBSERVED_ARROW_COUNTS.put(id, currentCount);
					if (previousCount != null && currentCount > previousCount) {
						matchArrowsToTarget(living, currentCount - previousCount);
					}
				}
			}

			// Pass 3: prune stale arrow records.
			Iterator<Map.Entry<Integer, TrackedArrow>> it = TRACKED_ARROWS.entrySet().iterator();
			while (it.hasNext()) {
				TrackedArrow arrow = it.next().getValue();
				if (arrow.consumed
						|| (clientTick - arrow.lastActiveTick) > IDLE_RETENTION_TICKS
						|| (arrow.unloadedTick >= 0L && (clientTick - arrow.unloadedTick) > UNLOAD_RETENTION_TICKS)) {
					it.remove();
				}
			}
		} catch (Exception e) {
			BetterArrowsMod.logOnce("Client-only arrow fallback tick failed", e);
		}
	}

	public static void onArrowUnload(AbstractArrow arrow) {
		if (StuckArrowClientCache.hasServerMod()) {
			return;
		}
		TrackedArrow tracked = TRACKED_ARROWS.get(arrow.getId());
		if (tracked != null) {
			tracked.unloadedTick = clientTick;
		} else {
			Vec3 vel = arrow.getDeltaMovement();
			if (vel.lengthSqr() > 1.0E-4) {
				Vec3 pos = arrow.position();
				TrackedArrow fresh = new TrackedArrow(pos.subtract(vel), pos, vel, clientTick);
				fresh.unloadedTick = clientTick;
				TRACKED_ARROWS.put(arrow.getId(), fresh);
			}
		}
	}

	public static void onLivingUnload(int entityId) {
		OBSERVED_ARROW_COUNTS.remove(entityId);
	}

	public static void clear() {
		TRACKED_ARROWS.clear();
		OBSERVED_ARROW_COUNTS.clear();
		clientTick = 0L;
	}

	/**
	 * Spawns local block-crumble particles when an arrow hits a block on a server that does not
	 * run Better Arrows.
	 */
	public static void onClientBlockImpact(BlockState state, BlockHitResult hitResult) {
		if (StuckArrowClientCache.hasServerMod()) {
			return;
		}
		Minecraft client = Minecraft.getInstance();
		ClientLevel level = client.level;
		if (level == null || state.isAir()) {
			return;
		}
		BetterArrowsConfig.ImpactParticles.Block config = BetterArrowsConfig.get().impactParticles.block;
		if (!config.enabled || config.count <= 0) {
			return;
		}
		Vec3 at = hitResult.getLocation();
		Vec3 normal = Compat.unitVec3(hitResult.getDirection());
		Vec3 spawn = at.add(normal.scale(0.1));
		BlockParticleOption option = new BlockParticleOption(ParticleTypes.BLOCK, state);
		RandomSource random = level.getRandom();
		for (int i = 0; i < config.count; i++) {
			double px = spawn.x + (random.nextDouble() - 0.5) * normal.x * 0.2;
			double py = spawn.y + (random.nextDouble() - 0.5) * normal.y * 0.2;
			double pz = spawn.z + (random.nextDouble() - 0.5) * normal.z * 0.2;
			double vx = (random.nextDouble() - 0.5) * 0.15 + normal.x * 0.08;
			double vy = (random.nextDouble() - 0.5) * 0.15 + normal.y * 0.08;
			double vz = (random.nextDouble() - 0.5) * 0.15 + normal.z * 0.08;
			level.addParticle(option, px, py, pz, vx, vy, vz);
		}
	}

	private static void updateArrow(AbstractArrow arrow) {
		Vec3 pos = arrow.position();
		Vec3 vel = arrow.getDeltaMovement();
		TrackedArrow existing = TRACKED_ARROWS.get(arrow.getId());
		if (existing == null) {
			if (vel.lengthSqr() > 1.0E-4) {
				TRACKED_ARROWS.put(arrow.getId(), new TrackedArrow(pos.subtract(vel), pos, vel, clientTick));
			}
			return;
		}
		Vec3 displacement = pos.subtract(existing.pos);
		if (displacement.lengthSqr() > 1.0E-5) {
			existing.prevPos = existing.pos;
			existing.pos = pos;
			existing.velocity = vel.lengthSqr() > 1.0E-4 ? vel : displacement;
			existing.lastActiveTick = clientTick;
			existing.unloadedTick = -1L;
		} else if (vel.lengthSqr() > 1.0E-4) {
			existing.velocity = vel;
			existing.lastActiveTick = clientTick;
			existing.unloadedTick = -1L;
		}
	}

	private static void matchArrowsToTarget(LivingEntity target, int hits) {
		AABB box = target.getBoundingBox();
		AABB inflated = box.inflate(0.35);
		AABB wide = box.inflate(0.75);
		Vec3 targetPos = target.position();

		for (int h = 0; h < hits; h++) {
			TrackedArrow bestArrow = null;
			Vec3 bestHitLocation = null;
			Vec3 bestDir = null;
			double bestScore = Double.POSITIVE_INFINITY;

			for (TrackedArrow candidate : TRACKED_ARROWS.values()) {
				if (candidate.consumed) {
					continue;
				}
				Vec3 dir = candidate.velocity.normalize();
				if (dir.lengthSqr() < 1.0E-8) {
					continue;
				}

				Vec3 rayStart = candidate.prevPos.subtract(dir.scale(1.5));
				Vec3 rayEnd = candidate.pos.add(dir.scale(3.0));

				int tier;
				Vec3 hitLocation;
				Optional<Vec3> direct = box.clip(rayStart, rayEnd);
				if (direct.isPresent()) {
					tier = 0;
					hitLocation = direct.get();
				} else {
					Optional<Vec3> near = inflated.clip(rayStart, rayEnd);
					if (near.isPresent()) {
						tier = 1;
						hitLocation = clampToBox(near.get(), box);
					} else {
						Optional<Vec3> broad = wide.clip(rayStart, rayEnd);
						if (broad.isPresent()) {
							tier = 2;
							hitLocation = clampToBox(broad.get(), box);
						} else {
							Vec3 closest = clampToBox(candidate.pos, box);
							if (candidate.pos.distanceToSqr(closest) > 6.25) { // > 2.5 blocks away
								continue;
							}
							tier = 3;
							hitLocation = closest;
						}
					}
				}

				double dist = candidate.pos.distanceTo(hitLocation);
				long age = Math.max(0L, clientTick - candidate.lastActiveTick);
				// Prefer tighter hitbox clips, fresher arrows, and arrows that were just discarded
				// (vanilla discards an arrow the instant it sticks in a living entity).
				double score = tier * 10.0 + dist + age * 0.35 + (candidate.unloadedTick >= 0L ? -0.3 : 0.0);
				if (score < bestScore) {
					bestScore = score;
					bestArrow = candidate;
					bestHitLocation = hitLocation;
					bestDir = dir;
				}
			}

			if (bestArrow == null || bestHitLocation == null || bestDir == null) {
				break;
			}
			bestArrow.consumed = true;
			Vec3 hitOffset = bestHitLocation
					.subtract(bestDir.scale(ANCHOR_PULLBACK))
					.subtract(targetPos);
			StuckArrowClientCache.onClientPredictedArrowStuck(
					target.getId(), hitOffset, bestDir, target.yBodyRot);
		}
	}

	private static Vec3 clampToBox(Vec3 point, AABB box) {
		return new Vec3(
				Math.clamp(point.x, box.minX, box.maxX),
				Math.clamp(point.y, box.minY, box.maxY),
				Math.clamp(point.z, box.minZ, box.maxZ));
	}
}
