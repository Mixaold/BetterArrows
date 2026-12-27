package net.betterarrows.mixin;

import net.betterarrows.BetterArrowsMod;
import net.betterarrows.compat.Compat;
import net.betterarrows.config.BetterArrowsConfig;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
//? if >=1.21.11 {
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
//? } else {
/*import net.minecraft.world.entity.projectile.AbstractArrow;
*///? }
//? if >=26.4 {
/*import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
*///? } else {
import net.minecraft.world.level.block.SoundType;
//? }
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Handles material impact sounds, block debris particles, ice sliding, and glancing-angle ricochet
 * when an arrow hits a block.
 */
@Mixin(AbstractArrow.class)
public abstract class AbstractArrowImpactMixin {
	@Unique
	private static final float BETTER_ARROWS$SOUND_UNTOUCHED = -1.0F;

	@Unique
	private static final double BETTER_ARROWS$BOUNCE_CLEARANCE = 0.05;

	@Unique
	private float betterArrows$impactSoundVolume = BETTER_ARROWS$SOUND_UNTOUCHED;

	@Unique
	private int betterArrows$bounces;

	@Unique
	private int betterArrows$slides;

	@Unique
	private int betterArrows$lastSlideTick = Integer.MIN_VALUE;

	@Unique
	//? if >=26.4 {
	/*private static final Map<ResourceKey<BlockSoundSet>, float[]> BETTER_ARROWS$BOUNCE = betterArrows$buildBounceTable();
	*///? } else {
	private static final Map<SoundType, float[]> BETTER_ARROWS$BOUNCE = betterArrows$buildBounceTable();
	//? }

	@Unique
	private static final float[] BETTER_ARROWS$DEFAULT_BOUNCE = { 0.5F, 0.5F };

	@Unique
	private static final int BETTER_ARROWS$ANGLE = 0;

	@Unique
	private static final int BETTER_ARROWS$ENERGY = 1;

	//? if >=26.4 {
	/*@Unique
	private static Map<ResourceKey<BlockSoundSet>, float[]> betterArrows$buildBounceTable() {
		Map<ResourceKey<BlockSoundSet>, float[]> map = new IdentityHashMap<>();
		betterArrows$bounceGroup(map, 1.0F, 1.0F,
				BlockSoundSets.STONE, BlockSoundSets.METAL, BlockSoundSets.GLASS, BlockSoundSets.ANVIL,
				BlockSoundSets.NETHERITE_BLOCK, BlockSoundSets.ANCIENT_DEBRIS, BlockSoundSets.LODESTONE, BlockSoundSets.CHAIN,
				BlockSoundSets.COPPER, BlockSoundSets.COPPER_BULB, BlockSoundSets.COPPER_GRATE, BlockSoundSets.LANTERN,
				BlockSoundSets.AMETHYST_BLOCK, BlockSoundSets.AMETHYST_CLUSTER, BlockSoundSets.CALCITE, BlockSoundSets.TUFF,
				BlockSoundSets.TUFF_BRICKS, BlockSoundSets.POLISHED_TUFF, BlockSoundSets.DEEPSLATE, BlockSoundSets.DEEPSLATE_BRICKS,
				BlockSoundSets.DEEPSLATE_TILES, BlockSoundSets.POLISHED_DEEPSLATE, BlockSoundSets.BASALT, BlockSoundSets.NETHER_BRICKS,
				BlockSoundSets.NETHERRACK, BlockSoundSets.BONE_BLOCK, BlockSoundSets.DRIPSTONE_BLOCK, BlockSoundSets.GILDED_BLACKSTONE,
				BlockSoundSets.NETHER_ORE, BlockSoundSets.NETHER_GOLD_ORE, BlockSoundSets.VAULT,
				BlockSoundSets.TRIAL_SPAWNER, BlockSoundSets.HEAVY_CORE, BlockSoundSets.IRON, BlockSoundSets.SPAWNER);
		betterArrows$bounceGroup(map, 0.55F, 0.55F,
				BlockSoundSets.WOOD, BlockSoundSets.BAMBOO_WOOD, BlockSoundSets.NETHER_WOOD, BlockSoundSets.CHERRY_WOOD,
				BlockSoundSets.BAMBOO, BlockSoundSets.LADDER, BlockSoundSets.SCAFFOLDING, BlockSoundSets.STEM,
				BlockSoundSets.HANGING_SIGN, BlockSoundSets.CHISELED_BOOKSHELF, BlockSoundSets.PACKED_MUD,
				BlockSoundSets.MUD_BRICKS, BlockSoundSets.RESIN_BRICKS, BlockSoundSets.SHELF);
		betterArrows$bounceGroup(map, 0.25F, 0.80F,
				BlockSoundSets.SAND, BlockSoundSets.SUSPICIOUS_SAND, BlockSoundSets.GRAVEL, BlockSoundSets.SUSPICIOUS_GRAVEL,
				BlockSoundSets.GRASS, BlockSoundSets.ROOTED_DIRT);
		betterArrows$bounceGroup(map, 0.0F, 0.0F,
				BlockSoundSets.SNOW, BlockSoundSets.POWDER_SNOW, BlockSoundSets.WOOL, BlockSoundSets.WET_GRASS,
				BlockSoundSets.MUD, BlockSoundSets.MUDDY_MANGROVE_ROOTS, BlockSoundSets.SOUL_SAND,
				BlockSoundSets.SOUL_SOIL, BlockSoundSets.SLIME_BLOCK, BlockSoundSets.HONEY_BLOCK, BlockSoundSets.SPONGE,
				BlockSoundSets.WET_SPONGE, BlockSoundSets.COBWEB, BlockSoundSets.MOSS, BlockSoundSets.MOSS_CARPET);
		return map;
	}

	@SafeVarargs
	@Unique
	private static void betterArrows$bounceGroup(
			Map<ResourceKey<BlockSoundSet>, float[]> map, float angle, float energy, ResourceKey<BlockSoundSet>... types) {
		float[] pair = { angle, energy };
		for (ResourceKey<BlockSoundSet> type : types) {
			map.put(type, pair);
		}
	}
	*///? } else {
	@Unique
	private static Map<SoundType, float[]> betterArrows$buildBounceTable() {
		Map<SoundType, float[]> map = new IdentityHashMap<>();
		// Hard and ringing (1.16.5+ base).
		betterArrows$bounceGroup(map, 1.0F, 1.0F,
				SoundType.STONE, SoundType.METAL, SoundType.GLASS, SoundType.ANVIL,
				SoundType.NETHERITE_BLOCK, SoundType.ANCIENT_DEBRIS, SoundType.LODESTONE, SoundType.CHAIN,
				SoundType.LANTERN, SoundType.BASALT, SoundType.NETHER_BRICKS, SoundType.NETHERRACK,
				SoundType.BONE_BLOCK, SoundType.GILDED_BLACKSTONE, SoundType.NETHER_ORE, SoundType.NETHER_GOLD_ORE);
		//? if >=1.18.2 {
		betterArrows$bounceGroup(map, 1.0F, 1.0F,
				SoundType.COPPER, SoundType.AMETHYST, SoundType.AMETHYST_CLUSTER, SoundType.CALCITE,
				SoundType.TUFF, SoundType.DEEPSLATE, SoundType.DEEPSLATE_BRICKS, SoundType.DEEPSLATE_TILES,
				SoundType.POLISHED_DEEPSLATE, SoundType.DRIPSTONE_BLOCK);
		//? }
		//? if >=1.20.4 {
		betterArrows$bounceGroup(map, 1.0F, 1.0F,
				SoundType.COPPER_BULB, SoundType.COPPER_GRATE, SoundType.TUFF_BRICKS,
				SoundType.POLISHED_TUFF, SoundType.TRIAL_SPAWNER);
		//? }
		//? if >=1.21 {
		betterArrows$bounceGroup(map, 1.0F, 1.0F, SoundType.VAULT, SoundType.HEAVY_CORE);
		//? }
		//? if >=1.21.3 {
		betterArrows$bounceGroup(map, 1.0F, 1.0F, SoundType.SPAWNER);
		//? }
		//? if >=1.21.5 {
		betterArrows$bounceGroup(map, 1.0F, 1.0F, SoundType.IRON);
		//? }

		// Wood & medium-hard (1.16.5+ base).
		betterArrows$bounceGroup(map, 0.55F, 0.55F,
				SoundType.WOOD, SoundType.BAMBOO, SoundType.LADDER, SoundType.SCAFFOLDING, SoundType.STEM);
		//? if >=1.19.2 {
		betterArrows$bounceGroup(map, 0.55F, 0.55F, SoundType.PACKED_MUD, SoundType.MUD_BRICKS);
		//? }
		//? if >=1.20.1 {
		betterArrows$bounceGroup(map, 0.55F, 0.55F,
				SoundType.BAMBOO_WOOD, SoundType.NETHER_WOOD, SoundType.CHERRY_WOOD,
				SoundType.HANGING_SIGN, SoundType.CHISELED_BOOKSHELF);
		//? }
		//? if >=1.21.4 {
		betterArrows$bounceGroup(map, 0.55F, 0.55F, SoundType.RESIN_BRICKS);
		//? }
		//? if >=1.21.10 {
		betterArrows$bounceGroup(map, 0.55F, 0.55F, SoundType.SHELF);
		//? }

		// Loose ground (1.16.5+ base).
		betterArrows$bounceGroup(map, 0.25F, 0.80F,
				SoundType.SAND, SoundType.GRAVEL, SoundType.GRASS);
		//? if >=1.18.2 {
		betterArrows$bounceGroup(map, 0.25F, 0.80F, SoundType.ROOTED_DIRT);
		//? }
		//? if >=1.20.1 {
		betterArrows$bounceGroup(map, 0.25F, 0.80F, SoundType.SUSPICIOUS_SAND, SoundType.SUSPICIOUS_GRAVEL);
		//? }

		// Soft and swallowing - never bounce (1.16.5+ base).
		betterArrows$bounceGroup(map, 0.0F, 0.0F,
				SoundType.SNOW, SoundType.WOOL, SoundType.WET_GRASS,
				SoundType.SOUL_SAND, SoundType.SOUL_SOIL, SoundType.SLIME_BLOCK, SoundType.HONEY_BLOCK);
		//? if >=1.18.2 {
		betterArrows$bounceGroup(map, 0.0F, 0.0F, SoundType.POWDER_SNOW, SoundType.MOSS, SoundType.MOSS_CARPET);
		//? }
		//? if >=1.19.2 {
		betterArrows$bounceGroup(map, 0.0F, 0.0F, SoundType.MUD, SoundType.MUDDY_MANGROVE_ROOTS);
		//? }
		//? if >=1.20.4 {
		betterArrows$bounceGroup(map, 0.0F, 0.0F, SoundType.SPONGE, SoundType.WET_SPONGE);
		//? }
		//? if >=1.21 {
		betterArrows$bounceGroup(map, 0.0F, 0.0F, SoundType.COBWEB);
		//? }
		return map;
	}

	@Unique
	private static void betterArrows$bounceGroup(
			Map<SoundType, float[]> map, float angle, float energy, SoundType... types) {
		float[] pair = { angle, energy };
		for (SoundType type : types) {
			map.put(type, pair);
		}
	}
	//? }

	@Inject(method = "onHitBlock", at = @At("HEAD"), cancellable = true)
	private void betterArrows$onImpact(BlockHitResult hitResult, CallbackInfo ci) {
		AbstractArrow self = (AbstractArrow) (Object) this;
		this.betterArrows$impactSoundVolume = BETTER_ARROWS$SOUND_UNTOUCHED;

		try {
			Level level = Compat.level(self);
			BlockState state = level.getBlockState(hitResult.getBlockPos());

			if (!Compat.isClientSide(level) && betterArrows$trySlide(self, hitResult, state)) {
				ci.cancel();
				return;
			}

			if (!Compat.isClientSide(level) && !Compat.isBlock(state, BetterArrowsMod.ARROWS_SLIDE_ON)
					&& betterArrows$tryRicochet(self, hitResult, state)) {
				ci.cancel();
				return;
			}

			betterArrows$chooseImpactSound(self, state);
		} catch (Exception e) {
			BetterArrowsMod.logOnce("Failed to handle an arrow's block impact", e);
		}
	}

	@Unique
	private void betterArrows$chooseImpactSound(AbstractArrow self, BlockState state) {
		BetterArrowsConfig.SurfaceSounds config = BetterArrowsConfig.get().surfaceSounds;
		if (!config.enabled) {
			return;
		}
		if (Compat.isBlock(state, BetterArrowsMod.NO_IMPACT_SOUND)) {
			this.betterArrows$impactSoundVolume = 0.0F;
			return;
		}
		//? if >=26.4 {
		/*state.getSounds(Compat.level(self)).stepSound().map(Holder::value).ifPresent(sound -> {
			self.setSoundEvent(sound);
			this.betterArrows$impactSoundVolume = config.volume;
		});
		*///? } else {
		self.setSoundEvent(state.getSoundType().getStepSound());
		this.betterArrows$impactSoundVolume = config.volume;
		//? }
	}

	@Redirect(
			method = "onHitBlock",
			at = @At(
					value = "INVOKE",
					//? if >=1.21.11 {
					target = "Lnet/minecraft/world/entity/projectile/arrow/AbstractArrow;playSound(Lnet/minecraft/sounds/SoundEvent;FF)V"))
					//? } else {
					/*target = "Lnet/minecraft/world/entity/projectile/AbstractArrow;playSound(Lnet/minecraft/sounds/SoundEvent;FF)V"))
					*///? }
	private void betterArrows$quieterImpactSound(AbstractArrow self, SoundEvent sound, float volume, float pitch) {
		float chosen = this.betterArrows$impactSoundVolume;
		if (chosen == BETTER_ARROWS$SOUND_UNTOUCHED) {
			self.playSound(sound, volume, pitch);
		} else if (chosen > 0.0F) {
			self.playSound(sound, chosen, pitch);
		}
	}

	@Inject(method = "onHitBlock", at = @At("RETURN"))
	private void betterArrows$landingParticles(BlockHitResult hitResult, CallbackInfo ci) {
		AbstractArrow self = (AbstractArrow) (Object) this;
		Level lvl = Compat.level(self);
		if (!(lvl instanceof ServerLevel)) {
			BetterArrowsMod.ClientBlockImpactHandler handler = BetterArrowsMod.clientBlockImpactHandler;
			if (handler != null) {
				try {
					BlockState state = lvl.getBlockState(hitResult.getBlockPos());
					handler.onClientBlockImpact(state, hitResult);
				} catch (Exception e) {
					BetterArrowsMod.logOnce("Failed to spawn client arrow impact particles", e);
				}
			}
			return;
		}
		ServerLevel level = (ServerLevel) lvl;
		try {
			BlockState state = level.getBlockState(hitResult.getBlockPos());
			betterArrows$spawnBlockParticles(level, state, hitResult, 1.0F);
		} catch (Exception e) {
			BetterArrowsMod.logOnce("Failed to spawn arrow impact particles", e);
		}
	}

	@Unique
	private static void betterArrows$spawnBlockParticles(
			ServerLevel level, BlockState state, BlockHitResult hitResult, float intensity) {
		BetterArrowsConfig.ImpactParticles.Block config = BetterArrowsConfig.get().impactParticles.block;
		if (!config.enabled || state.isAir()) {
			return;
		}
		int count = Math.round(config.count * intensity);
		if (count <= 0) {
			return;
		}

		Vec3 at = hitResult.getLocation();
		Vec3 normal = Compat.unitVec3(hitResult.getDirection());
		Vec3 spawn = at.add(normal.scale(0.1));
		level.sendParticles(
				new BlockParticleOption(ParticleTypes.BLOCK, state),
				spawn.x, spawn.y, spawn.z,
				count,
				normal.x * 0.1, normal.y * 0.1, normal.z * 0.1,
				0.05);
	}

	@Unique
	private boolean betterArrows$trySlide(AbstractArrow self, BlockHitResult hitResult, BlockState state) {
		BetterArrowsConfig.IceSlide config = BetterArrowsConfig.get().iceSlide;
		if (!config.enabled || !Compat.isBlock(state, BetterArrowsMod.ARROWS_SLIDE_ON)) {
			return false;
		}
		if (this.betterArrows$slides >= config.maxSlides) {
			return false;
		}

		Vec3 velocity = self.getDeltaMovement();
		double speed = velocity.length();
		if (!Double.isFinite(speed) || speed <= 0.0) {
			return false;
		}

		Vec3 normal = Compat.unitVec3(hitResult.getDirection());
		double alongNormal = velocity.dot(normal);
		if (alongNormal >= 0.0) {
			return false;
		}

		double angleFromSurfaceDegrees = betterArrows$angleFromSurface(alongNormal, speed);
		if (angleFromSurfaceDegrees > config.maxAngleDegrees || self.isInWater()) {
			if (speed < config.minSpeed) {
				if (hitResult.getDirection() == Direction.UP) {
					return false;
				}
				betterArrows$setPos(self, hitResult.getLocation().add(normal.scale(BETTER_ARROWS$BOUNCE_CLEARANCE)));
				self.setDeltaMovement(normal.scale(0.02).add(0.0, -0.05, 0.0));
				Compat.markNeedsSync(self);
				this.betterArrows$slides++;
				return true;
			}
			state.onProjectileHit(Compat.level(self), state, hitResult, self);
			if (!self.isAlive()) {
				return true;
			}
			betterArrows$setPos(self, hitResult.getLocation().add(normal.scale(BETTER_ARROWS$BOUNCE_CLEARANCE)));
			self.setDeltaMovement(betterArrows$bounceOff(
					velocity, normal, alongNormal, angleFromSurfaceDegrees, config.hardBounceKept));
			Compat.markNeedsSync(self);
			this.betterArrows$slides++;
			betterArrows$playBounceEffects(self, state, hitResult, (float) (speed / 3.0));
			return true;
		}

		int elapsed = Compat.clamp(self.tickCount - this.betterArrows$lastSlideTick, 1, 5);
		double kept = Math.pow(config.speedKept, elapsed);
		Vec3 along = velocity.subtract(normal.scale(alongNormal * (1.0 - config.normalKept))).scale(kept);
		if (along.length() < config.minSpeed) {
			return false;
		}

		state.onProjectileHit(Compat.level(self), state, hitResult, self);
		if (!self.isAlive()) {
			return true;
		}

		betterArrows$setPos(self, hitResult.getLocation().add(normal.scale(BETTER_ARROWS$BOUNCE_CLEARANCE)));
		self.setDeltaMovement(along);
		Compat.markNeedsSync(self);
		this.betterArrows$slides++;
		this.betterArrows$lastSlideTick = self.tickCount;

		if (-alongNormal > config.minSpeed) {
			betterArrows$playBounceEffects(self, state, hitResult, (float) (speed / 3.0));
		}
		return true;
	}

	@Unique
	private boolean betterArrows$tryRicochet(AbstractArrow self, BlockHitResult hitResult, BlockState state) {
		BetterArrowsConfig.Ricochet config = BetterArrowsConfig.get().ricochet;
		if (!config.enabled || this.betterArrows$bounces >= config.maxBounces) {
			return false;
		}

		Vec3 velocity = self.getDeltaMovement();
		double speed = velocity.length();
		if (!(speed >= config.minSpeed) || !Double.isFinite(speed)) {
			return false;
		}

		//? if >=26.4 {
		/*float[] bounce = state.getSounds()
				.map(key -> BETTER_ARROWS$BOUNCE.getOrDefault(key, BETTER_ARROWS$DEFAULT_BOUNCE))
				.orElse(BETTER_ARROWS$DEFAULT_BOUNCE);
		*///? } else {
		float[] bounce = BETTER_ARROWS$BOUNCE.getOrDefault(state.getSoundType(), BETTER_ARROWS$DEFAULT_BOUNCE);
		//? }
		if (bounce[BETTER_ARROWS$ANGLE] <= 0.0F) {
			return false;
		}

		if (state.is(BlockTags.LEAVES)) {
			return false;
		}

		Direction face = hitResult.getDirection();
		Vec3 normal = Compat.unitVec3(face);
		double alongNormal = velocity.dot(normal);
		if (alongNormal >= 0.0) {
			return false;
		}

		double angleFromSurfaceDegrees = betterArrows$angleFromSurface(alongNormal, speed);
		if (angleFromSurfaceDegrees > config.maxGlancingAngleDegrees * bounce[BETTER_ARROWS$ANGLE]) {
			return false;
		}

		state.onProjectileHit(Compat.level(self), state, hitResult, self);
		if (!self.isAlive()) {
			return true;
		}

		Vec3 reflected = betterArrows$bounceOff(velocity, normal, alongNormal, angleFromSurfaceDegrees,
				config.energyRetained * bounce[BETTER_ARROWS$ENERGY]);
		betterArrows$setPos(self, hitResult.getLocation().add(normal.scale(BETTER_ARROWS$BOUNCE_CLEARANCE)));
		self.setDeltaMovement(reflected);
		Compat.markNeedsSync(self);
		this.betterArrows$bounces++;

		betterArrows$playBounceEffects(self, state, hitResult, (float) (speed / 3.0));
		return true;
	}

	@Unique
	private static void betterArrows$setPos(AbstractArrow self, Vec3 pos) {
		self.setPos(pos.x, pos.y, pos.z);
	}

	@Unique
	private static double betterArrows$angleFromSurface(double alongNormal, double speed) {
		return Math.toDegrees(Math.asin(Math.min(-alongNormal / speed, 1.0)));
	}

	@Unique
	private static Vec3 betterArrows$bounceOff(
			Vec3 velocity, Vec3 normal, double alongNormal, double angleFromSurfaceDegrees, double kept) {
		double glancing = Math.cos(Math.toRadians(angleFromSurfaceDegrees));
		return velocity.subtract(normal.scale(2.0 * alongNormal)).scale(kept * glancing);
	}

	@Unique
	private static void betterArrows$playBounceEffects(
			AbstractArrow self, BlockState state, BlockHitResult hitResult, float intensity) {
		BetterArrowsConfig.SurfaceSounds soundConfig = BetterArrowsConfig.get().surfaceSounds;
		if (soundConfig.enabled && !Compat.isBlock(state, BetterArrowsMod.NO_IMPACT_SOUND)) {
			//? if >=26.4 {
			/*state.getSounds(Compat.level(self)).stepSound().map(Holder::value)
					.ifPresent(sound -> self.playSound(sound, soundConfig.volume * 0.8F, 1.5F));
			*///? } else {
			self.playSound(state.getSoundType().getStepSound(), soundConfig.volume * 0.8F, 1.5F);
			//? }
		}
		Level lvl = Compat.level(self);
		if (lvl instanceof ServerLevel) {
			betterArrows$spawnBlockParticles((ServerLevel) lvl, state, hitResult, Math.min(intensity, 1.0F) * 0.5F);
		}
	}
}
