package net.betterarrows.forge116.mixin;

import net.betterarrows.config.BetterArrowsConfig;
import net.betterarrows.forge116.BetterArrowsForge116;
import net.minecraft.block.BlockState;
import net.minecraft.block.SoundType;
import net.minecraft.entity.projectile.AbstractArrowEntity;
import net.minecraft.particles.BlockParticleData;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Direction;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.server.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.IdentityHashMap;
import java.util.Map;

@Mixin(AbstractArrowEntity.class)
public abstract class AbstractArrowImpact116Mixin {
	@Unique private static final float BETTER_ARROWS$SOUND_UNTOUCHED = -1.0F;
	@Unique private static final double BETTER_ARROWS$BOUNCE_CLEARANCE = 0.05;
	@Unique private static final float[] BETTER_ARROWS$DEFAULT_BOUNCE = { 0.5F, 0.5F };
	@Unique private static final Map<SoundType, float[]> BETTER_ARROWS$BOUNCE = betterArrows$buildBounceTable();

	@Unique private float betterArrows$impactSoundVolume = BETTER_ARROWS$SOUND_UNTOUCHED;
	@Unique private int betterArrows$bounces;
	@Unique private int betterArrows$slides;
	@Unique private int betterArrows$lastSlideTick = Integer.MIN_VALUE;

	@Unique
	private static Map<SoundType, float[]> betterArrows$buildBounceTable() {
		Map<SoundType, float[]> map = new IdentityHashMap<>();
		betterArrows$group(map, 1.0F, 1.0F, SoundType.STONE, SoundType.METAL, SoundType.GLASS, SoundType.ANVIL,
				SoundType.NETHERITE_BLOCK, SoundType.ANCIENT_DEBRIS, SoundType.LODESTONE, SoundType.CHAIN,
				SoundType.LANTERN, SoundType.BASALT, SoundType.NETHER_BRICKS, SoundType.NETHERRACK,
				SoundType.BONE_BLOCK, SoundType.GILDED_BLACKSTONE, SoundType.NETHER_ORE, SoundType.NETHER_GOLD_ORE);
		betterArrows$group(map, 0.55F, 0.55F, SoundType.WOOD, SoundType.BAMBOO, SoundType.LADDER, SoundType.SCAFFOLDING, SoundType.STEM);
		betterArrows$group(map, 0.25F, 0.80F, SoundType.SAND, SoundType.GRAVEL, SoundType.GRASS);
		betterArrows$group(map, 0.0F, 0.0F, SoundType.SNOW, SoundType.WOOL, SoundType.WET_GRASS,
				SoundType.SOUL_SAND, SoundType.SOUL_SOIL, SoundType.SLIME_BLOCK, SoundType.HONEY_BLOCK);
		return map;
	}

	@Unique
	private static void betterArrows$group(Map<SoundType, float[]> map, float a, float e, SoundType... types) {
		float[] pair = { a, e };
		for (SoundType t : types) map.put(t, pair);
	}

	@Inject(method = "onHitBlock", at = @At("HEAD"), cancellable = true)
	private void betterArrows$onImpact(BlockRayTraceResult hitResult, CallbackInfo ci) {
		AbstractArrowEntity self = (AbstractArrowEntity) (Object) this;
		this.betterArrows$impactSoundVolume = BETTER_ARROWS$SOUND_UNTOUCHED;
		try {
			BlockState state = self.level.getBlockState(hitResult.getBlockPos());
			if (!self.level.isClientSide && betterArrows$trySlide(self, hitResult, state)) {
				ci.cancel();
				return;
			}
			if (!self.level.isClientSide && !state.is(BetterArrowsForge116.ARROWS_SLIDE_ON)
					&& betterArrows$tryRicochet(self, hitResult, state)) {
				ci.cancel();
				return;
			}
			BetterArrowsConfig.SurfaceSounds sc = BetterArrowsConfig.get().surfaceSounds;
			if (sc.enabled) {
				if (state.is(BetterArrowsForge116.NO_IMPACT_SOUND)) {
					this.betterArrows$impactSoundVolume = 0.0F;
				} else {
					self.setSoundEvent(state.getSoundType().getStepSound());
					this.betterArrows$impactSoundVolume = sc.volume;
				}
			}
		} catch (Exception e) {
			BetterArrowsForge116.logOnce("Failed to handle arrow block impact", e);
		}
	}

	@Redirect(
			method = "onHitBlock",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/projectile/AbstractArrowEntity;playSound(Lnet/minecraft/util/SoundEvent;FF)V"))
	private void betterArrows$quieterImpactSound(AbstractArrowEntity self, SoundEvent sound, float volume, float pitch) {
		float chosen = this.betterArrows$impactSoundVolume;
		if (chosen == BETTER_ARROWS$SOUND_UNTOUCHED) self.playSound(sound, volume, pitch);
		else if (chosen > 0.0F) self.playSound(sound, chosen, pitch);
	}

	@Inject(method = "onHitBlock", at = @At("RETURN"))
	private void betterArrows$landingParticles(BlockRayTraceResult hitResult, CallbackInfo ci) {
		AbstractArrowEntity self = (AbstractArrowEntity) (Object) this;
		if (!(self.level instanceof ServerWorld)) {
			BetterArrowsForge116.ClientBlockImpactHandler h = BetterArrowsForge116.clientBlockImpactHandler;
			if (h != null) {
				try {
					h.onClientBlockImpact(self.level.getBlockState(hitResult.getBlockPos()), hitResult);
				} catch (Exception e) {
					BetterArrowsForge116.logOnce("Failed client impact particles", e);
				}
			}
			return;
		}
		try {
			ServerWorld level = (ServerWorld) self.level;
			betterArrows$spawnParticles(level, level.getBlockState(hitResult.getBlockPos()), hitResult, 1.0F);
		} catch (Exception e) {
			BetterArrowsForge116.logOnce("Failed server impact particles", e);
		}
	}

	@Unique
	private static Vector3d betterArrows$unitVec(Direction d) {
		return new Vector3d(d.getStepX(), d.getStepY(), d.getStepZ());
	}

	@Unique
	private static void betterArrows$spawnParticles(ServerWorld level, BlockState state, BlockRayTraceResult hit, float intensity) {
		BetterArrowsConfig.ImpactParticles.Block cfg = BetterArrowsConfig.get().impactParticles.block;
		if (!cfg.enabled || state.isAir()) return;
		int count = Math.round(cfg.count * intensity);
		if (count <= 0) return;
		Vector3d normal = betterArrows$unitVec(hit.getDirection());
		Vector3d spawn = hit.getLocation().add(normal.scale(0.1));
		level.sendParticles(new BlockParticleData(ParticleTypes.BLOCK, state),
				spawn.x, spawn.y, spawn.z, count, normal.x * 0.1, normal.y * 0.1, normal.z * 0.1, 0.05);
	}

	@Unique
	private boolean betterArrows$trySlide(AbstractArrowEntity self, BlockRayTraceResult hit, BlockState state) {
		BetterArrowsConfig.IceSlide cfg = BetterArrowsConfig.get().iceSlide;
		if (!cfg.enabled || !state.is(BetterArrowsForge116.ARROWS_SLIDE_ON) || this.betterArrows$slides >= cfg.maxSlides) return false;
		Vector3d vel = self.getDeltaMovement();
		double speed = vel.length();
		if (!Double.isFinite(speed) || speed <= 0.0) return false;
		Vector3d normal = betterArrows$unitVec(hit.getDirection());
		double alongNormal = vel.dot(normal);
		if (alongNormal >= 0.0) return false;
		double angle = Math.toDegrees(Math.asin(Math.min(-alongNormal / speed, 1.0)));
		if (angle > cfg.maxAngleDegrees || self.isInWater()) {
			if (speed < cfg.minSpeed) {
				if (hit.getDirection() == Direction.UP) return false;
				self.setPos(hit.getLocation().x + normal.x * BETTER_ARROWS$BOUNCE_CLEARANCE,
						hit.getLocation().y + normal.y * BETTER_ARROWS$BOUNCE_CLEARANCE,
						hit.getLocation().z + normal.z * BETTER_ARROWS$BOUNCE_CLEARANCE);
				self.setDeltaMovement(normal.scale(0.02).add(0.0, -0.05, 0.0));
				self.hasImpulse = true;
				this.betterArrows$slides++;
				return true;
			}
			state.onProjectileHit(self.level, state, hit, self);
			if (!self.isAlive()) return true;
			Vector3d p = hit.getLocation().add(normal.scale(BETTER_ARROWS$BOUNCE_CLEARANCE));
			self.setPos(p.x, p.y, p.z);
			self.setDeltaMovement(vel.subtract(normal.scale(2.0 * alongNormal)).scale(cfg.hardBounceKept * Math.cos(Math.toRadians(angle))));
			self.hasImpulse = true;
			this.betterArrows$slides++;
			betterArrows$playBounce(self, state, hit, (float) (speed / 3.0));
			return true;
		}
		int elapsed = Math.max(1, Math.min(5, self.tickCount - this.betterArrows$lastSlideTick));
		Vector3d along = vel.subtract(normal.scale(alongNormal * (1.0 - cfg.normalKept))).scale(Math.pow(cfg.speedKept, elapsed));
		if (along.length() < cfg.minSpeed) return false;
		state.onProjectileHit(self.level, state, hit, self);
		if (!self.isAlive()) return true;
		Vector3d p = hit.getLocation().add(normal.scale(BETTER_ARROWS$BOUNCE_CLEARANCE));
		self.setPos(p.x, p.y, p.z);
		self.setDeltaMovement(along);
		self.hasImpulse = true;
		this.betterArrows$slides++;
		this.betterArrows$lastSlideTick = self.tickCount;
		if (-alongNormal > cfg.minSpeed) betterArrows$playBounce(self, state, hit, (float) (speed / 3.0));
		return true;
	}

	@Unique
	private boolean betterArrows$tryRicochet(AbstractArrowEntity self, BlockRayTraceResult hit, BlockState state) {
		BetterArrowsConfig.Ricochet cfg = BetterArrowsConfig.get().ricochet;
		if (!cfg.enabled || this.betterArrows$bounces >= cfg.maxBounces) return false;
		Vector3d vel = self.getDeltaMovement();
		double speed = vel.length();
		if (!(speed >= cfg.minSpeed) || !Double.isFinite(speed)) return false;
		float[] b = BETTER_ARROWS$BOUNCE.getOrDefault(state.getSoundType(), BETTER_ARROWS$DEFAULT_BOUNCE);
		if (b[0] <= 0.0F || state.is(BlockTags.LEAVES)) return false;
		Vector3d normal = betterArrows$unitVec(hit.getDirection());
		double alongNormal = vel.dot(normal);
		if (alongNormal >= 0.0) return false;
		double angle = Math.toDegrees(Math.asin(Math.min(-alongNormal / speed, 1.0)));
		if (angle > cfg.maxGlancingAngleDegrees * b[0]) return false;
		state.onProjectileHit(self.level, state, hit, self);
		if (!self.isAlive()) return true;
		Vector3d p = hit.getLocation().add(normal.scale(BETTER_ARROWS$BOUNCE_CLEARANCE));
		self.setPos(p.x, p.y, p.z);
		self.setDeltaMovement(vel.subtract(normal.scale(2.0 * alongNormal)).scale(cfg.energyRetained * b[1] * Math.cos(Math.toRadians(angle))));
		self.hasImpulse = true;
		this.betterArrows$bounces++;
		betterArrows$playBounce(self, state, hit, (float) (speed / 3.0));
		return true;
	}

	@Unique
	private static void betterArrows$playBounce(AbstractArrowEntity self, BlockState state, BlockRayTraceResult hit, float intensity) {
		BetterArrowsConfig.SurfaceSounds sc = BetterArrowsConfig.get().surfaceSounds;
		if (sc.enabled && !state.is(BetterArrowsForge116.NO_IMPACT_SOUND)) {
			self.playSound(state.getSoundType().getStepSound(), sc.volume * 0.8F, 1.5F);
		}
		if (self.level instanceof ServerWorld) {
			betterArrows$spawnParticles((ServerWorld) self.level, state, hit, Math.min(intensity, 1.0F) * 0.5F);
		}
	}
}
