package net.betterarrows.client;

import net.betterarrows.client.render.PoseMath;
//? if <1.21.10 {
/*import com.mojang.blaze3d.vertex.PoseStack;
*///? }
import net.minecraft.world.phys.Vec3;

/**
 * Tracks whether we are currently inside the world's entity submission, so an arrow is only ever
 * RESOLVED against a pose that actually describes the world (G17 GUI-pose guard).
 */
public final class LevelRenderTracker {
	private static boolean seenLevelEntitySubmit;
	private static boolean insideLevelEntitySubmit;
	private static Vec3 entitySubmitCameraPos = Vec3.ZERO;
	private static Vec3 radianteCameraPos;
	/**
	 * On 1.16.5-1.20.4, LevelRenderer#renderLevel passes a PoseStack that already carries the
	 * camera's view rotation matrix V into renderEntity; on 1.21+ it passes a fresh identity
	 * PoseStack (so this stays null).
	 */
	private static PoseMath.Mat4 entitySubmitBasePose;

	private LevelRenderTracker() {
	}

	public static void setEntitySubmitCameraPos(Vec3 pos) {
		if (pos != null) {
			entitySubmitCameraPos = pos;
		}
	}

	public static Vec3 entitySubmitCameraPos() {
		return radianteCameraPos != null ? radianteCameraPos : entitySubmitCameraPos;
	}

	public static PoseMath.Mat4 entitySubmitBasePose() {
		return entitySubmitBasePose;
	}

	public static void setEntitySubmitBasePose(PoseMath.Mat4 pose) {
		entitySubmitBasePose = pose;
	}

	public static Vec3 swapRadianteCameraPos(Vec3 pos) {
		Vec3 previous = radianteCameraPos;
		radianteCameraPos = pos;
		return previous;
	}

	//? if <1.21.10 {
	/*public static void setEntitySubmitCameraPos(double x, double y, double z) {
		Vec3 current = entitySubmitCameraPos;
		if (current.x != x || current.y != y || current.z != z) {
			entitySubmitCameraPos = new Vec3(x, y, z);
		}
	}

	public static boolean isUntransformed(PoseStack.Pose pose) {
		return PoseMath.Mat4.from(pose).isUntransformed();
	}
	*///? }

	public static void beginLevelEntitySubmit() {
		seenLevelEntitySubmit = true;
		insideLevelEntitySubmit = true;
	}

	public static void endLevelEntitySubmit() {
		insideLevelEntitySubmit = false;
		entitySubmitBasePose = null;
	}

	public static boolean isRenderingLevel() {
		return radianteCameraPos != null || insideLevelEntitySubmit || !seenLevelEntitySubmit;
	}

	private static long passCounter;

	public static long nextRenderPass() {
		return ++passCounter;
	}
}
