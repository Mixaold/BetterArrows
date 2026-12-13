package net.betterarrows.client.mixin;

import net.betterarrows.client.LevelRenderTracker;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LevelRenderer;
//? if >=1.21.10 {
import net.minecraft.client.renderer.SubmitNodeCollector;
//? } else {
/*import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
*///? }
//? if >=26.1 {
import net.minecraft.client.renderer.state.level.LevelRenderState;
//? } elif >=1.21.10 {
/*import net.minecraft.client.renderer.state.LevelRenderState;
*///? }
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Brackets the exact call that submits world entities, so
 * {@link net.betterarrows.client.render.StuckArrowRenderLayer} only ever RESOLVES an arrow (the
 * once-per-arrow, frozen-forever step) against a pose that describes the world - see
 * {@link LevelRenderTracker}.
 *
 * <p>This has to be {@code submitEntities} specifically. {@code LevelRenderEvents.START_MAIN} and
 * {@code END_MAIN} look like the obvious bracket but are not: they fire inside {@code addMainPass},
 * which is the GPU draw phase and runs strictly AFTER {@code submitFeatures} (where entity render
 * layers are actually invoked and collected). Gating on those events leaves the flag false for
 * every single layer submit, so nothing ever resolves and no arrow is ever drawn at all.
 *
 * <p>{@code submitEntities} exists from 1.21.9 on (1.21.10 / 1.21.11 call it from the main pass
 * lambda, 26.2 from {@code submitFeatures}; either way every entity layer is submitted inside it -
 * javap -c: it is the only caller of {@code EntityRenderDispatcher#submit}). Before that, entities
 * are drawn immediately, one {@code private renderEntity(Entity, double, double, double, float,
 * PoseStack, MultiBufferSource)} call each - on 1.21.1 straight from {@code renderLevel}, on 1.21.2 -
 * 1.21.8 from {@code renderEntities} inside the main pass - and that call, the only caller of
 * {@code EntityRenderDispatcher#render} in {@code LevelRenderer}, is the bracket there. The GUI entity
 * preview reaches the entity renderer through {@code EntityRenderDispatcher} directly, never
 * through either method.
 */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererSubmitEntitiesMixin {
	//? if >=1.21.10 {
	// require = 0 on both: LevelRenderTracker is deliberately fail-open, so if a future Minecraft
	// renames this method the mod falls back to resolving anywhere rather than refusing to start.
	@Inject(method = "submitEntities", at = @At("HEAD"), require = 0)
	private void betterArrows$beginEntitySubmit(PoseStack poseStack, LevelRenderState levelRenderState,
			SubmitNodeCollector collector, CallbackInfo ci) {
		LevelRenderTracker.beginLevelEntitySubmit();
		// Taken from the frame's own render state, never from the live camera - see the field's
		// javadoc in LevelRenderTracker for what goes wrong otherwise.
		if (levelRenderState != null && levelRenderState.cameraRenderState != null) {
			LevelRenderTracker.setEntitySubmitCameraPos(levelRenderState.cameraRenderState.pos);
		}
	}

	@Inject(method = "submitEntities", at = @At("RETURN"), require = 0)
	private void betterArrows$endEntitySubmit(PoseStack poseStack, LevelRenderState levelRenderState,
			SubmitNodeCollector collector, CallbackInfo ci) {
		LevelRenderTracker.endLevelEntitySubmit();
	}
	//? } else {
	/*// require = 0 on both, for the same reason as on later versions: the tracker is fail-open.
	@Inject(method = "renderEntity", at = @At("HEAD"), require = 0)
	private void betterArrows$beginEntitySubmit(Entity entity, double cameraX, double cameraY, double cameraZ,
			float partialTick, PoseStack poseStack, MultiBufferSource buffers, CallbackInfo ci) {
		// The world pass hands renderEntity a fresh PoseStack (javap -c: new PoseStack() in
		// renderLevel on 1.21.1 / in the main pass lambda on 1.21.2 - 1.21.8, passed on untouched);
		// the view rotation lives in RenderSystem's model-view matrix, not on it. A pass that calls
		// this private method with a view transform baked into the pose stack - a shader mod's
		// shadow pass calls it through an invoker - is not the world pass, and a resolution made
		// against that pose would be frozen rotated. Such a call keeps the bracket closed, and it
		// does not count as having seen the bracket, so fail-open still works if every call is like
		// that.
		if (LevelRenderTracker.isUntransformed(poseStack.last().pose())) {
			LevelRenderTracker.beginLevelEntitySubmit();
			// The camera position renderEntity places this entity against (it draws it at
			// lerped position - camera), i.e. what cameraRenderState.pos is on later versions.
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
	*///? }
}
