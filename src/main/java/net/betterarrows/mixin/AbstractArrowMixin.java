package net.betterarrows.mixin;

import net.betterarrows.BetterArrowsMod;
import net.betterarrows.StuckArrowRecord;
import net.betterarrows.StuckArrowStorage;
import net.betterarrows.compat.Compat;
import net.betterarrows.config.BetterArrowsConfig;
import net.betterarrows.network.ArrowStuckPayload;
import net.betterarrows.network.BetterArrowsNetwork;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
//? if >=1.21.11 {
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
//? } else {
/*import net.minecraft.world.entity.projectile.AbstractArrow;
*///? }
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Captures the exact {@link EntityHitResult} position vanilla computes on hit and immediately
 * discards, split across HEAD and RETURN so only hits that actually increase vanilla's arrow count
 * are recorded.
 */
@Mixin(AbstractArrow.class)
public abstract class AbstractArrowMixin {
	@Unique
	private static final double BETTER_ARROWS$ANCHOR_PULLBACK = 0.2;

	@Unique
	private int betterArrows$arrowCountBeforeHit = -1;

	//? if >=1.21.3 {
	@Redirect(
			method = "onHitEntity",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/world/entity/Entity;hurtOrSimulate(Lnet/minecraft/world/damagesource/DamageSource;F)Z"))
	private boolean betterArrows$noInvulnerabilityBounce(Entity target, DamageSource source, float damage) {
		return betterArrows$finishHurt(target, target.hurtOrSimulate(source, damage));
	}
	//? } else {
	/*@Redirect(
			method = "onHitEntity",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/world/entity/Entity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"))
	private boolean betterArrows$noInvulnerabilityBounce(Entity target, DamageSource source, float damage) {
		return betterArrows$finishHurt(target, target.hurt(source, damage));
	}
	*///? }

	@Unique
	private boolean betterArrows$finishHurt(Entity target, boolean hurt) {
		if (hurt || !BetterArrowsConfig.get().stickThroughInvulnerability.enabled) {
			return hurt;
		}
		if (!(target instanceof LivingEntity) || Compat.isClientSide(Compat.level(target))) {
			return false;
		}
		LivingEntity living = (LivingEntity) target;
		if (Compat.invulnerableTime(living) <= 10 || Compat.isBlocking(living)) {
			return false;
		}
		return true;
	}

	@Inject(method = "onHitEntity", at = @At("HEAD"))
	private void betterArrows$noteArrowCountBeforeHit(EntityHitResult hitResult, CallbackInfo ci) {
		this.betterArrows$arrowCountBeforeHit = -1;
		AbstractArrow self = (AbstractArrow) (Object) this;
		if (Compat.isClientSide(Compat.level(self))) {
			return;
		}
		if (hitResult.getEntity() instanceof LivingEntity) {
			this.betterArrows$arrowCountBeforeHit = ((LivingEntity) hitResult.getEntity()).getArrowCount();
		}
	}

	@Inject(method = "onHitEntity", at = @At("RETURN"))
	private void betterArrows$captureHitPoint(EntityHitResult hitResult, CallbackInfo ci) {
		int before = this.betterArrows$arrowCountBeforeHit;
		this.betterArrows$arrowCountBeforeHit = -1;
		if (before < 0) {
			return;
		}
		if (!(hitResult.getEntity() instanceof LivingEntity)) {
			return;
		}
		LivingEntity target = (LivingEntity) hitResult.getEntity();
		if (target.getArrowCount() <= before) {
			return;
		}

		AbstractArrow self = (AbstractArrow) (Object) this;
		if (!BetterArrowsConfig.get().stuckArrows.enabled) {
			return;
		}
		try {
			betterArrows$record(self, target, hitResult);
		} catch (Exception e) {
			BetterArrowsMod.logOnce("Failed to capture a stuck-arrow hit point", e);
		}
	}

	@Unique
	private static void betterArrows$record(AbstractArrow self, LivingEntity target, EntityHitResult hitResult) {
		Vec3 direction = self.getDeltaMovement().normalize();
		if (direction.lengthSqr() < 1.0E-8) {
			return;
		}

		//? if >=1.21.3 {
		Vec3 rawHit = hitResult.getLocation();
		Vec3 hitLocation = target.getBoundingBox()
				.clip(rawHit, rawHit.add(direction))
				.orElse(rawHit);
		//? } else {
		/*Vec3 start = self.position();
		Vec3 end = start.add(self.getDeltaMovement());
		Optional<Vec3> direct = target.getBoundingBox().clip(start, end);
		Vec3 hitLocation;
		if (direct.isPresent()) {
			hitLocation = direct.get();
		} else {
			Optional<Vec3> inflated = target.getBoundingBox().inflate(0.3).clip(start, end);
			hitLocation = inflated.orElse(hitResult.getLocation());
		}
		*///? }
		Vec3 hitOffset = hitLocation
				.subtract(direction.scale(BETTER_ARROWS$ANCHOR_PULLBACK))
				.subtract(target.position());
		if (!betterArrows$isFinite(hitOffset) || !betterArrows$isFinite(direction)) {
			return;
		}

		long hitId = ThreadLocalRandom.current().nextLong();
		float bodyYaw = target.yBodyRot;

		ArrowStuckPayload payload = new ArrowStuckPayload(hitId, target.getId(), hitOffset, direction, bodyYaw);
		BetterArrowsNetwork.sendToTracking(target, payload);
		StuckArrowStorage.add(target, new StuckArrowRecord(hitId, hitOffset, direction, bodyYaw));
	}

	@Unique
	private static boolean betterArrows$isFinite(Vec3 v) {
		return Double.isFinite(v.x) && Double.isFinite(v.y) && Double.isFinite(v.z);
	}
}
