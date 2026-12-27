package net.betterarrows.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.betterarrows.client.LevelRenderTracker;
//? if <1.21 {
/*import net.betterarrows.client.render.PoseMath;
*///? }
import net.minecraft.client.renderer.LevelRenderer;
//? if >=1.21.10 {
import net.minecraft.client.renderer.SubmitNodeCollector;
//? } else {
/*import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
*///? }
//? if >=26.1 {
import net.minecraft.client.renderer.state.level.LevelRenderState;
//? } else if >=1.21.10 {
/*import net.minecraft.client.renderer.state.LevelRenderState;
*///? }
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererSubmitEntitiesMixin {
	//? if >=1.21.10 {
	@Inject(method = "submitEntities", at = @At("HEAD"), require = 0)
	private void betterArrows$beginEntitySubmit(PoseStack poseStack, LevelRenderState levelRenderState,
			SubmitNodeCollector collector, CallbackInfo ci) {
		LevelRenderTracker.beginLevelEntitySubmit();
		if (levelRenderState != null && levelRenderState.cameraRenderState != null) {
			LevelRenderTracker.setEntitySubmitCameraPos(levelRenderState.cameraRenderState.pos);
		}
	}

	@Inject(method = "submitEntities", at = @At("RETURN"), require = 0)
	private void betterArrows$endEntitySubmit(PoseStack poseStack, LevelRenderState levelRenderState,
			SubmitNodeCollector collector, CallbackInfo ci) {
		LevelRenderTracker.endLevelEntitySubmit();
	}
	//? } else if >=1.21 {
	/*@Inject(method = "renderEntity", at = @At("HEAD"), require = 0)
	private void betterArrows$beginEntitySubmit(Entity entity, double cameraX, double cameraY, double cameraZ,
			float partialTick, PoseStack poseStack, MultiBufferSource buffers, CallbackInfo ci) {
		if (LevelRenderTracker.isUntransformed(poseStack.last())) {
			LevelRenderTracker.beginLevelEntitySubmit();
			LevelRenderTracker.setEntitySubmitCameraPos(cameraX, cameraY, cameraZ);
		} else {
			LevelRenderTracker.endLevelEntitySubmit();
		}
	}

	@Inject(method = "renderEntity", at = @At("RETURN"), require = 0)
	private void betterArrows$endEntitySubmit(Entity entity, double cameraX, double cameraY, double cameraZ,
			float partialTick, PoseStack poseStack, MultiBufferSource buffers, CallbackInfo ci) {
		LevelRenderTracker.endLevelEntitySubmit();
	}
	*///? } else {
	/*@Inject(method = "renderEntity", at = @At("HEAD"), require = 0)
	private void betterArrows$beginEntitySubmit(Entity entity, double cameraX, double cameraY, double cameraZ,
			float partialTick, PoseStack poseStack, MultiBufferSource buffers, CallbackInfo ci) {
		PoseMath.Mat4 base = PoseMath.Mat4.from(poseStack.last());
		if (base.isPureRotation()) {
			LevelRenderTracker.beginLevelEntitySubmit();
			LevelRenderTracker.setEntitySubmitCameraPos(cameraX, cameraY, cameraZ);
			LevelRenderTracker.setEntitySubmitBasePose(base);
		} else {
			LevelRenderTracker.endLevelEntitySubmit();
		}
	}

	@Inject(method = "renderEntity", at = @At("RETURN"), require = 0)
	private void betterArrows$endEntitySubmit(Entity entity, double cameraX, double cameraY, double cameraZ,
			float partialTick, PoseStack poseStack, MultiBufferSource buffers, CallbackInfo ci) {
		LevelRenderTracker.endLevelEntitySubmit();
	}
	*///? }
}
