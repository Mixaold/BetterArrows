package net.betterarrows.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
//? if >=26.3 {
/*import com.mojang.blaze3d.vertex.PoseStack;
import net.betterarrows.client.LevelRenderTracker;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
*///? }

@Pseudo
@Mixin(targets = "com.g2806.radiante.client.render.EntityManager", remap = false)
public abstract class RadianteEntitySubmitMixin {
	//? if >=26.3 {
	/*@Redirect(method = "collect", require = 0, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/entity/EntityRenderDispatcher;submit("
					+ "Lnet/minecraft/client/renderer/entity/state/EntityRenderState;"
					+ "Lnet/minecraft/client/renderer/state/level/CameraRenderState;"
					+ "DDDLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;)V"))
	private static void betterArrows$submitWithRadianteCamera(EntityRenderDispatcher dispatcher,
			EntityRenderState state, CameraRenderState camera, double x, double y, double z,
			PoseStack poses, SubmitNodeCollector collector) {
		// Radiante submits directly, outside vanilla's LevelRenderer.submitEntities bracket.
		Vec3 previous = LevelRenderTracker.swapRadianteCameraPos(camera.pos);
		try {
			dispatcher.submit(state, camera, x, y, z, poses, collector);
		} finally {
			LevelRenderTracker.swapRadianteCameraPos(previous);
		}
	}
	*///? }
}
