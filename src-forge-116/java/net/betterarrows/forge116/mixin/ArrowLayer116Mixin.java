package net.betterarrows.forge116.mixin;

import net.betterarrows.config.BetterArrowsConfig;
import net.betterarrows.forge116.client.StuckArrowClient116;
import net.minecraft.client.renderer.entity.layers.ArrowLayer;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ArrowLayer.class)
public abstract class ArrowLayer116Mixin {
	@Inject(method = "numStuck", at = @At("RETURN"), cancellable = true, require = 0)
	private void betterArrows$dontDoubleDraw(LivingEntity entity, CallbackInfoReturnable<Integer> cir) {
		if (!BetterArrowsConfig.get().stuckArrows.enabled) return;
		if (entity instanceof StuckArrowClient116.RenderAccess) {
			for (StuckArrowClient116.Entry e : ((StuckArrowClient116.RenderAccess) entity).betterArrows$getStuckArrows()) {
				if (e.isResolved()) {
					cir.setReturnValue(0);
					return;
				}
			}
		}
	}
}
