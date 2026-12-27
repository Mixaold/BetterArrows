package net.betterarrows.forge116.mixin;

import net.betterarrows.config.BetterArrowsConfig;
import net.betterarrows.forge116.BetterArrowsForge116;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.AbstractArrowEntity;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.EntityRayTraceResult;
import net.minecraft.util.math.vector.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

@Mixin(AbstractArrowEntity.class)
public abstract class AbstractArrow116Mixin {
	@Unique
	private int betterArrows$arrowCountBeforeHit = -1;

	@Redirect(
			method = "onHitEntity",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;hurt(Lnet/minecraft/util/DamageSource;F)Z"))
	private boolean betterArrows$noInvulnerabilityBounce(Entity target, DamageSource source, float damage) {
		boolean hurt = target.hurt(source, damage);
		if (hurt || !BetterArrowsConfig.get().stickThroughInvulnerability.enabled) {
			return hurt;
		}
		if (!(target instanceof LivingEntity) || target.level.isClientSide) {
			return false;
		}
		LivingEntity living = (LivingEntity) target;
		return living.invulnerableTime > 10 && !living.isBlocking();
	}

	@Inject(method = "onHitEntity", at = @At("HEAD"))
	private void betterArrows$noteArrowCountBeforeHit(EntityRayTraceResult hitResult, CallbackInfo ci) {
		this.betterArrows$arrowCountBeforeHit = -1;
		AbstractArrowEntity self = (AbstractArrowEntity) (Object) this;
		if (self.level.isClientSide) return;
		if (hitResult.getEntity() instanceof LivingEntity) {
			this.betterArrows$arrowCountBeforeHit = ((LivingEntity) hitResult.getEntity()).getArrowCount();
		}
	}

	@Inject(method = "onHitEntity", at = @At("RETURN"))
	private void betterArrows$captureHitPoint(EntityRayTraceResult hitResult, CallbackInfo ci) {
		int before = this.betterArrows$arrowCountBeforeHit;
		this.betterArrows$arrowCountBeforeHit = -1;
		if (before < 0 || !(hitResult.getEntity() instanceof LivingEntity)) return;
		LivingEntity target = (LivingEntity) hitResult.getEntity();
		if (target.getArrowCount() <= before || !BetterArrowsConfig.get().stuckArrows.enabled) return;

		AbstractArrowEntity self = (AbstractArrowEntity) (Object) this;
		try {
			Vector3d direction = self.getDeltaMovement().normalize();
			if (direction.lengthSqr() < 1.0E-8) return;
			Vector3d start = self.position();
			Vector3d end = start.add(self.getDeltaMovement());
			Optional<Vector3d> direct = target.getBoundingBox().clip(start, end);
			Vector3d hitLoc = direct.isPresent() ? direct.get()
					: target.getBoundingBox().inflate(0.3).clip(start, end).orElse(hitResult.getLocation());
			Vector3d hitOffset = hitLoc.subtract(direction.scale(0.2)).subtract(target.position());
			if (!Double.isFinite(hitOffset.x) || !Double.isFinite(hitOffset.y) || !Double.isFinite(hitOffset.z)) return;
			long hitId = ThreadLocalRandom.current().nextLong();
			float bodyYaw = target.yBodyRot;
			BetterArrowsForge116.sendToTracking(target,
					new BetterArrowsForge116.ArrowStuckPacket(hitId, target.getId(), hitOffset, direction, bodyYaw));
			BetterArrowsForge116.addRecord(target,
					new BetterArrowsForge116.Record(hitId, hitOffset, direction, bodyYaw));
		} catch (Exception e) {
			BetterArrowsForge116.logOnce("Failed to capture stuck-arrow hit point", e);
		}
	}
}
