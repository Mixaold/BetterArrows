package net.betterarrows.client.mixin;

import net.betterarrows.client.StuckArrowClientCache;
import net.betterarrows.client.state.StuckArrowsAccess;
import net.betterarrows.config.BetterArrowsConfig;
import net.minecraft.client.renderer.entity.layers.ArrowLayer;
//? if >=1.21.10 {
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
//? } else if >=1.21.3 {
/*import net.minecraft.client.renderer.entity.state.PlayerRenderState;
*///? } else {
/*import net.minecraft.world.entity.LivingEntity;
*///? }
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ArrowLayer.class)
public abstract class ArrowLayerMixin {
	@Inject(method = "numStuck", at = @At("RETURN"), cancellable = true, require = 0)
	//? if >=1.21.10 {
	private void betterArrows$dontDoubleDraw(AvatarRenderState state, CallbackInfoReturnable<Integer> cir) {
	//? } else if >=1.21.3 {
	/*private void betterArrows$dontDoubleDraw(PlayerRenderState state, CallbackInfoReturnable<Integer> cir) {
	*///? } else {
	/*private void betterArrows$dontDoubleDraw(LivingEntity state, CallbackInfoReturnable<Integer> cir) {
	*///? }
		if (!BetterArrowsConfig.get().stuckArrows.enabled) {
			return;
		}
		if (state instanceof StuckArrowsAccess) {
			StuckArrowsAccess access = (StuckArrowsAccess) state;
			for (StuckArrowClientCache.Entry entry : access.betterArrows$getStuckArrows()) {
				if (entry.isResolved()) {
					cir.setReturnValue(0);
					return;
				}
			}
		}
	}
}
