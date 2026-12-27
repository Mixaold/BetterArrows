package net.betterarrows.forge116.mixin;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.betterarrows.forge116.client.StuckArrowClient116;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldRenderer.class)
public abstract class LevelRenderer116Mixin {
	@Inject(method = "renderEntity", at = @At("HEAD"), require = 0)
	private void betterArrows$begin(Entity entity, double cx, double cy, double cz, float pt,
			MatrixStack ps, IRenderTypeBuffer buffers, CallbackInfo ci) {
		StuckArrowClient116.beginLevelEntitySubmit(cx, cy, cz, ps.last());
	}

	@Inject(method = "renderEntity", at = @At("RETURN"), require = 0)
	private void betterArrows$end(Entity entity, double cx, double cy, double cz, float pt,
			MatrixStack ps, IRenderTypeBuffer buffers, CallbackInfo ci) {
		StuckArrowClient116.endLevelEntitySubmit();
	}
}
