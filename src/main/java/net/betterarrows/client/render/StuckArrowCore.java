package net.betterarrows.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.betterarrows.BetterArrowsMod;
import net.betterarrows.client.LevelRenderTracker;
import net.betterarrows.client.StuckArrowClientCache;
import net.betterarrows.client.mixin.ModelPartAccessor;
import net.betterarrows.config.BetterArrowsConfig;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;

/**
 * Renders each stuck arrow anchored to the specific model cube closest to the real hit point,
 * oriented along the arrow's real flight direction at the moment of impact.
 *
 * <p>Preserves all 32 placement/stability guards across every Minecraft version 1.16.5-26.4.1.
 */
public final class StuckArrowCore {
	private static final float PIXELS_PER_BLOCK = 16.0F;
	private static final float MAX_RESOLVE_DIST_SQ = 144.0F;
	private static final float DEPTH_PENALTY = 4.0F;
	private static final double MAX_LOCAL_OFFSET_BLOCKS = 16.0;
	private static final int MAX_RESOLVES_PER_FRAME = 4;
	private static final int DEBUG_DRAW_EVERY = 60;
	private static final int MAX_UNWIND = 64;

	private static int debugDrawCounter;

	private StuckArrowCore() {
	}

	@FunctionalInterface
	public interface ModelRoots {
		void forEachRoot(PoseStack poseStack, RootVisitor visitor);
	}

	@FunctionalInterface
	public interface RootVisitor {
		boolean visit(ModelPart part, String path);
	}

	@FunctionalInterface
	public interface ArrowDrawer {
		void draw(PoseStack poseStack);
	}

	public static ModelRoots singleRoot(ModelPart root) {
		return (poseStack, visitor) -> visitor.visit(root, "");
	}

	public static void unwind(PoseStack poseStack, PoseStack.Pose base) {
		try {
			for (int i = 0; i < MAX_UNWIND && poseStack.last() != base; i++) {
				poseStack.popPose();
			}
		} catch (RuntimeException e) {
			// Original failure is what gets logged.
		}
	}

	private static final class Best {
		float score = Float.MAX_VALUE;
		float distSq = Float.MAX_VALUE;
		String partPath;
		int cubeIndex = -1;
		Vec3 offsetBlocks;
		PoseMath.Mat4 poseMatrix;
	}

	public static void render(PoseStack poseStack, List<StuckArrowClientCache.Entry> arrows,
			double x, double y, double z, float bodyRot, float headYaw, long renderPass,
			ModelRoots roots, ArrowDrawer drawer) {
		boolean canResolve = LevelRenderTracker.isRenderingLevel();
		int resolveBudget = MAX_RESOLVES_PER_FRAME;
		int remaining = 0;
		for (StuckArrowClientCache.Entry entry : arrows) {
			if (canResolve && resolveBudget > 0 && !entry.isResolved() && !entry.givenUp()) {
				resolveBudget--;
				resolve(entry, poseStack, x, y, z, bodyRot, roots);
			}
			if (entry.isResolved()) {
				remaining++;
			}
		}
		if (remaining == 0) {
			return;
		}

		int[] left = { remaining };
		roots.forEachRoot(poseStack, (part, path) -> {
			left[0] = renderMatching(part, poseStack, path, arrows, drawer, bodyRot, headYaw, renderPass, left[0]);
			return left[0] > 0;
		});
	}

	private static int renderMatching(ModelPart part, PoseStack poseStack, String path,
			List<StuckArrowClientCache.Entry> arrows, ArrowDrawer drawer, float bodyRot, float headYaw,
			long renderPass, int remaining) {
		ModelPartAccessor accessor = (ModelPartAccessor) (Object) part;
		List<ModelPart.Cube> cubes = accessor.betterArrows$cubes();
		//? if >=1.18.2 {
		Map<String, ModelPart> children = accessor.betterArrows$children();
		if (cubes.isEmpty() && children.isEmpty()) {
			return remaining;
		}
		//? } else {
		/*List<ModelPart> children = accessor.betterArrows$children();
		if (cubes.isEmpty() && children.isEmpty()) {
			return remaining;
		}
		*///? }

		poseStack.pushPose();
		part.translateAndRotate(poseStack);

		for (StuckArrowClientCache.Entry entry : arrows) {
			if (remaining <= 0) {
				break;
			}
			if (path.equals(entry.resolvedPartPath)) {
				renderArrow(poseStack, drawer, bodyRot, headYaw, renderPass, entry);
				remaining--;
			}
		}

		if (remaining > 0) {
			String childPath = path + "/";
			//? if >=1.18.2 {
			for (Map.Entry<String, ModelPart> child : children.entrySet()) {
				if (remaining == 0) {
					break;
				}
				remaining = renderMatching(child.getValue(), poseStack, childPath + child.getKey(), arrows, drawer,
						bodyRot, headYaw, renderPass, remaining);
			}
			//? } else {
			/*for (int i = 0; i < children.size(); i++) {
				if (remaining == 0) {
					break;
				}
				remaining = renderMatching(children.get(i), poseStack, childPath + "#" + i, arrows, drawer,
						bodyRot, headYaw, renderPass, remaining);
			}
			*///? }
		}

		poseStack.popPose();
		return remaining;
	}

	private static void renderArrow(PoseStack poseStack, ArrowDrawer drawer, float bodyRot, float headYaw,
			long renderPass, StuckArrowClientCache.Entry entry) {
		Vec3 offset = entry.boneLocalOffset;
		Vec3 dir = entry.boneLocalDirection;
		if (offset == null || dir == null) {
			return;
		}

		if (entry.lastRenderedPass == renderPass) {
			return;
		}
		entry.lastRenderedPass = renderPass;

		if (BetterArrowsConfig.get().debugLogging && ++debugDrawCounter % DEBUG_DRAW_EVERY == 0) {
			float[] fwd = PoseMath.Mat4.from(poseStack.last()).transformDir(0.0F, 0.0F, 1.0F);
			if (fwd != null) {
				BetterArrowsMod.LOGGER.info("[stuck/draw] part='{}' boneFwd=({}, {}, {}) headYaw={} bodyYaw={}",
						entry.resolvedPartPath, fwd[0], fwd[1], fwd[2], headYaw, bodyRot);
			}
		}

		poseStack.pushPose();
		poseStack.translate(offset.x, offset.y, offset.z);

		float[] accumulatedScale = PoseMath.Mat4.from(poseStack.last()).getScale();
		poseStack.scale(safeInverse(accumulatedScale[0]), safeInverse(accumulatedScale[1]), safeInverse(accumulatedScale[2]));

		PoseMath.rotateFromPosX(poseStack, (float) dir.x, (float) dir.y, (float) dir.z);

		drawer.draw(poseStack);

		poseStack.popPose();
	}

	private static float safeInverse(float scale) {
		return Float.isFinite(scale) && scale != 0.0F ? 1.0F / scale : 1.0F;
	}

	private static void resolve(StuckArrowClientCache.Entry entry, PoseStack poseStack, double x, double y, double z,
			float bodyRot, ModelRoots roots) {
		entry.resolveAttempts++;

		Vec3 entityPos = new Vec3(x, y, z);
		float yawDeltaDegrees = Mth.wrapDegrees(entry.hitBodyYaw - bodyRot);
		float yawDeltaRadians = yawDeltaDegrees * ((float) Math.PI / 180.0F);
		Vec3 correctedWorldPos = entityPos.add(entry.hitOffset.yRot(yawDeltaRadians));
		Vec3 correctedDirection = entry.hitDirection.yRot(yawDeltaRadians);

		Vec3 cameraPos = LevelRenderTracker.entitySubmitCameraPos();
		Vec3 cameraRelativePos = correctedWorldPos.subtract(cameraPos);
		float tx = (float) cameraRelativePos.x;
		float ty = (float) cameraRelativePos.y;
		float tz = (float) cameraRelativePos.z;
		float tdx = (float) correctedDirection.x;
		float tdy = (float) correctedDirection.y;
		float tdz = (float) correctedDirection.z;
		if (!Float.isFinite(tx) || !Float.isFinite(ty) || !Float.isFinite(tz)
				|| !Float.isFinite(tdx) || !Float.isFinite(tdy) || !Float.isFinite(tdz)) {
			return;
		}
		PoseMath.Mat4 basePose = LevelRenderTracker.entitySubmitBasePose();
		if (basePose != null) {
			float[] vp = basePose.transformPoint(tx, ty, tz);
			float[] vd = basePose.transformDir(tdx, tdy, tdz);
			if (vp == null || vd == null) {
				return;
			}
			tx = vp[0];
			ty = vp[1];
			tz = vp[2];
			tdx = vd[0];
			tdy = vd[1];
			tdz = vd[2];
		}

		final float ftx = tx, fty = ty, ftz = tz, ftdx = tdx, ftdy = tdy, ftdz = tdz;
		Best best = new Best();
		roots.forEachRoot(poseStack, (part, path) -> {
			searchCubes(part, poseStack, path, ftx, fty, ftz, ftdx, ftdy, ftdz, best);
			return true;
		});

		if (best.partPath == null || best.distSq > MAX_RESOLVE_DIST_SQ) {
			if (BetterArrowsConfig.get().debugLogging) {
				BetterArrowsMod.LOGGER.info("[stuck] REJECTED part='{}' distSq={} (limit {})",
						best.partPath, best.distSq, MAX_RESOLVE_DIST_SQ);
			}
			return;
		}

		PoseMath.Mat4 winnerInverse = best.poseMatrix.invert();
		if (winnerInverse == null) {
			return;
		}
		float[] localDir = winnerInverse.transformDir(tdx, tdy, tdz);
		if (localDir == null) {
			return;
		}
		Vec3 direction = new Vec3(localDir[0], localDir[1], localDir[2]).normalize();

		if (BetterArrowsConfig.get().debugLogging) {
			BetterArrowsMod.LOGGER.info("[stuck] part='{}' cube={} distSq={} offset={} attempts={}",
					best.partPath, best.cubeIndex, best.distSq, best.offsetBlocks, entry.resolveAttempts);
		}

		if (best.offsetBlocks == null || best.offsetBlocks.length() > MAX_LOCAL_OFFSET_BLOCKS) {
			return;
		}

		entry.resolvedPartPath = best.partPath;
		entry.resolvedCubeIndex = best.cubeIndex;
		entry.boneLocalOffset = best.offsetBlocks;
		entry.boneLocalDirection = direction;
	}

	private static void searchCubes(ModelPart part, PoseStack poseStack, String path,
			float tx, float ty, float tz, float tdx, float tdy, float tdz, Best best) {
		searchCubes(part, poseStack, path, tx, ty, tz, tdx, tdy, tdz, best, "", PoseMath.Mat4.from(poseStack.last()));
	}

	private static void searchCubes(ModelPart part, PoseStack poseStack, String path,
			float tx, float ty, float tz, float tdx, float tdy, float tdz,
			Best best, String anchorPath, PoseMath.Mat4 anchorPose) {
		ModelPartAccessor accessor = (ModelPartAccessor) (Object) part;
		List<ModelPart.Cube> cubes = accessor.betterArrows$cubes();
		//? if >=1.18.2 {
		Map<String, ModelPart> children = accessor.betterArrows$children();
		if (cubes.isEmpty() && children.isEmpty()) {
			return;
		}
		//? } else {
		/*List<ModelPart> children = accessor.betterArrows$children();
		if (cubes.isEmpty() && children.isEmpty()) {
			return;
		}
		*///? }

		poseStack.pushPose();
		part.translateAndRotate(poseStack);

		PoseMath.Mat4 currentPose = PoseMath.Mat4.from(poseStack.last());
		if (!isInjectedNode(path)) {
			anchorPath = path;
			anchorPose = currentPose;
		}

		if (!cubes.isEmpty()) {
			PoseMath.Mat4 inverse = currentPose.invert();
			if (inverse != null) {
				float[] localBlocks = inverse.transformPoint(tx, ty, tz);
				if (localBlocks != null) {
					float lx = localBlocks[0] * PIXELS_PER_BLOCK;
					float ly = localBlocks[1] * PIXELS_PER_BLOCK;
					float lz = localBlocks[2] * PIXELS_PER_BLOCK;
					if (Float.isFinite(lx) && Float.isFinite(ly) && Float.isFinite(lz)) {
						for (int cubeIndex = 0; cubeIndex < cubes.size(); cubeIndex++) {
							scoreCube(cubes.get(cubeIndex), path, cubeIndex, lx, ly, lz,
									inverse, tdx, tdy, tdz, currentPose, best, anchorPath, anchorPose);
						}
					}
				}
			}
		}

		String childPath = path + "/";
		//? if >=1.18.2 {
		for (Map.Entry<String, ModelPart> child : children.entrySet()) {
			searchCubes(child.getValue(), poseStack, childPath + child.getKey(),
					tx, ty, tz, tdx, tdy, tdz, best, anchorPath, anchorPose);
		}
		//? } else {
		/*for (int i = 0; i < children.size(); i++) {
			searchCubes(children.get(i), poseStack, childPath + "#" + i,
					tx, ty, tz, tdx, tdy, tdz, best, anchorPath, anchorPose);
		}
		*///? }

		poseStack.popPose();
	}

	private static String lastSegment(String path) {
		int slash = path.lastIndexOf('/');
		return slash < 0 ? path : path.substring(slash + 1);
	}

	private static boolean isInjectedNode(String path) {
		return lastSegment(path).startsWith("EMF_");
	}

	private static void scoreCube(ModelPart.Cube cube, String path, int cubeIndex,
			float lx, float ly, float lz, PoseMath.Mat4 inverse,
			float tdx, float tdy, float tdz, PoseMath.Mat4 currentPose,
			Best best, String anchorPath, PoseMath.Mat4 anchorPose) {
		if (!isUsable(cube)) {
			return;
		}

		float clampedX = clamp(lx, cube.minX, cube.maxX);
		float clampedY = clamp(ly, cube.minY, cube.maxY);
		float clampedZ = clamp(lz, cube.minZ, cube.maxZ);
		float dx = lx - clampedX;
		float dy = ly - clampedY;
		float dz = lz - clampedZ;
		float distSq = dx * dx + dy * dy + dz * dz;
		if (!Float.isFinite(distSq) || distSq > MAX_RESOLVE_DIST_SQ) {
			return;
		}

		float score = distSq + DEPTH_PENALTY * depth(path);
		if (score >= best.score) {
			return;
		}

		float finalX = clampedX;
		float finalY = clampedY;
		float finalZ = clampedZ;

		float[] dirLocal = inverse.transformDir(tdx, tdy, tdz);
		if (dirLocal != null) {
			float[] onPath = distSq == 0.0F
					? rayEntryFace(lx, ly, lz, dirLocal[0], dirLocal[1], dirLocal[2], cube)
					: rayEnterFromOutside(lx, ly, lz, dirLocal[0], dirLocal[1], dirLocal[2], cube);
			if (onPath != null) {
				finalX = onPath[0];
				finalY = onPath[1];
				finalZ = onPath[2];
			}
		}

		float[] worldPt = currentPose.transformPoint(
				finalX / PIXELS_PER_BLOCK, finalY / PIXELS_PER_BLOCK, finalZ / PIXELS_PER_BLOCK);
		if (worldPt == null) {
			return;
		}
		PoseMath.Mat4 anchorInverse = anchorPose.invert();
		if (anchorInverse == null) {
			return;
		}
		float[] anchorLocal = anchorInverse.transformPoint(worldPt[0], worldPt[1], worldPt[2]);
		if (anchorLocal == null) {
			return;
		}

		best.score = score;
		best.distSq = distSq;
		best.partPath = anchorPath;
		best.cubeIndex = cubeIndex;
		best.offsetBlocks = new Vec3(anchorLocal[0], anchorLocal[1], anchorLocal[2]);
		best.poseMatrix = anchorPose.copy();
	}

	private static int depth(String path) {
		int levels = 0;
		for (int i = 0; i < path.length(); i++) {
			if (path.charAt(i) == '/') {
				levels++;
			}
		}
		return levels;
	}

	private static boolean isUsable(ModelPart.Cube cube) {
		return cube.minX <= cube.maxX && cube.minY <= cube.maxY && cube.minZ <= cube.maxZ
				&& Float.isFinite(cube.minX) && Float.isFinite(cube.maxX)
				&& Float.isFinite(cube.minY) && Float.isFinite(cube.maxY)
				&& Float.isFinite(cube.minZ) && Float.isFinite(cube.maxZ);
	}

	private static float clamp(float value, float min, float max) {
		if (value < min) {
			return min;
		}
		return value > max ? max : value;
	}

	private static float[] rayEnterFromOutside(float px, float py, float pz, float dx, float dy, float dz,
			ModelPart.Cube cube) {
		float tEntry = Float.NEGATIVE_INFINITY;
		float tExit = Float.POSITIVE_INFINITY;

		if (Math.abs(dx) > 1.0E-6F) {
			float t1 = (cube.minX - px) / dx;
			float t2 = (cube.maxX - px) / dx;
			tEntry = Math.max(tEntry, Math.min(t1, t2));
			tExit = Math.min(tExit, Math.max(t1, t2));
		} else if (px < cube.minX || px > cube.maxX) {
			return null;
		}

		if (Math.abs(dy) > 1.0E-6F) {
			float t1 = (cube.minY - py) / dy;
			float t2 = (cube.maxY - py) / dy;
			tEntry = Math.max(tEntry, Math.min(t1, t2));
			tExit = Math.min(tExit, Math.max(t1, t2));
		} else if (py < cube.minY || py > cube.maxY) {
			return null;
		}

		if (Math.abs(dz) > 1.0E-6F) {
			float t1 = (cube.minZ - pz) / dz;
			float t2 = (cube.maxZ - pz) / dz;
			tEntry = Math.max(tEntry, Math.min(t1, t2));
			tExit = Math.min(tExit, Math.max(t1, t2));
		} else if (pz < cube.minZ || pz > cube.maxZ) {
			return null;
		}

		if (tExit < 0.0F || tEntry > tExit || !Float.isFinite(tEntry)) {
			return null;
		}

		float t = Math.max(tEntry, 0.0F);
		return new float[] { px + dx * t, py + dy * t, pz + dz * t };
	}

	private static float[] rayEntryFace(float px, float py, float pz, float dx, float dy, float dz,
			ModelPart.Cube cube) {
		float bx = -dx;
		float by = -dy;
		float bz = -dz;
		float tEntry = Float.NEGATIVE_INFINITY;
		float tExit = Float.POSITIVE_INFINITY;

		if (Math.abs(bx) > 1.0E-6F) {
			float t1 = (cube.minX - px) / bx;
			float t2 = (cube.maxX - px) / bx;
			tEntry = Math.max(tEntry, Math.min(t1, t2));
			tExit = Math.min(tExit, Math.max(t1, t2));
		} else if (px < cube.minX || px > cube.maxX) {
			return null;
		}

		if (Math.abs(by) > 1.0E-6F) {
			float t1 = (cube.minY - py) / by;
			float t2 = (cube.maxY - py) / by;
			tEntry = Math.max(tEntry, Math.min(t1, t2));
			tExit = Math.min(tExit, Math.max(t1, t2));
		} else if (py < cube.minY || py > cube.maxY) {
			return null;
		}

		if (Math.abs(bz) > 1.0E-6F) {
			float t1 = (cube.minZ - pz) / bz;
			float t2 = (cube.maxZ - pz) / bz;
			tEntry = Math.max(tEntry, Math.min(t1, t2));
			tExit = Math.min(tExit, Math.max(t1, t2));
		} else if (pz < cube.minZ || pz > cube.maxZ) {
			return null;
		}

		if (tExit < 0.0F || tEntry > tExit || !Float.isFinite(tExit)) {
			return null;
		}

		float t = Math.max(tExit, 0.0F);
		return new float[] { px + bx * t, py + by * t, pz + bz * t };
	}
}
