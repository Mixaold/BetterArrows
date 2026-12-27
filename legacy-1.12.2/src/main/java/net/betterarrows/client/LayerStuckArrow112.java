package net.betterarrows.client;

import net.betterarrows.BetterArrows112Config;
import net.betterarrows.BetterArrows112Mod;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelBox;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderLivingBase;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityTippedArrow;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import java.lang.ref.WeakReference;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

@SideOnly(Side.CLIENT)
public final class LayerStuckArrow112 implements LayerRenderer<EntityLivingBase> {
	private static final float PIXELS_PER_BLOCK = 16.0F;
	private static final float MAX_RESOLVE_DIST_SQ = 144.0F;
	private static final float DEPTH_PENALTY = 4.0F;
	private static final double MAX_LOCAL_OFFSET_BLOCKS = 16.0;
	private static final int MAX_RESOLVES_PER_FRAME = 4;

	private static final FloatBuffer GL_BUF = BufferUtils.createFloatBuffer(16);
	private static final FloatBuffer ROT_BUF = BufferUtils.createFloatBuffer(16);

	private final RenderLivingBase<EntityLivingBase> renderer;
	private WeakReference<EntityTippedArrow> dummyArrow = new WeakReference<>(null);

	public LayerStuckArrow112(RenderLivingBase<EntityLivingBase> renderer) {
		this.renderer = renderer;
	}

	@Override
	public void doRenderLayer(EntityLivingBase entity, float limbSwing, float limbSwingAmount, float partialTicks,
			float ageInTicks, float netHeadYaw, float headPitch, float scale) {
		List<BetterArrows112Client.Entry> arrows = BetterArrows112Client.getForRender(
				entity.getEntityId(), entity.getArrowCountInEntity());
		if (arrows.isEmpty()) return;

		ModelBase model = this.renderer.getMainModel();
		if (model == null || model.boxList == null || model.boxList.isEmpty()) return;

		List<ModelRenderer> roots = findRoots(model.boxList);
		if (roots.isEmpty()) return;

		float[] baseMv = readModelView();
		boolean canResolve = BetterArrows112Client.currentRenderIsWorld && BetterArrows112Client.currentViewMatrix != null;
		float bodyRot = lerpRot(entity.prevRenderYawOffset, entity.renderYawOffset, partialTicks);
		int budget = MAX_RESOLVES_PER_FRAME;
		int remaining = 0;

		for (BetterArrows112Client.Entry entry : arrows) {
			if (canResolve && budget > 0 && !entry.isResolved() && !entry.givenUp()) {
				budget--;
				resolve(entry, roots, baseMv, BetterArrows112Client.currentViewMatrix,
						BetterArrows112Client.currentRenderX,
						BetterArrows112Client.currentRenderY,
						BetterArrows112Client.currentRenderZ,
						bodyRot, scale);
			}
			if (entry.isResolved()) remaining++;
		}
		if (remaining == 0) return;

		RenderHelper.disableStandardItemLighting();
		try {
			for (int i = 0; i < roots.size() && remaining > 0; i++) {
				remaining = renderMatching(roots.get(i), "/#" + i, arrows, entity.world, partialTicks, scale, remaining);
			}
		} finally {
			RenderHelper.enableStandardItemLighting();
		}
	}

	private static List<ModelRenderer> findRoots(List<ModelRenderer> boxList) {
		Set<ModelRenderer> children = Collections.newSetFromMap(new IdentityHashMap<ModelRenderer, Boolean>());
		for (ModelRenderer mr : boxList) {
			if (mr != null && mr.childModels != null) {
				children.addAll(mr.childModels);
			}
		}
		List<ModelRenderer> roots = new ArrayList<>();
		for (ModelRenderer mr : boxList) {
			if (mr != null && !children.contains(mr)) {
				roots.add(mr);
			}
		}
		return roots;
	}

	private int renderMatching(ModelRenderer part, String path, List<BetterArrows112Client.Entry> arrows,
			World world, float partialTicks, float scale, int remaining) {
		if (part.isHidden || !part.showModel) return remaining;

		GlStateManager.pushMatrix();
		applyPartTransformGL(part, scale);

		for (BetterArrows112Client.Entry entry : arrows) {
			if (remaining <= 0) break;
			if (path.equals(entry.resolvedPartPath)) {
				drawEntry(entry, world, partialTicks);
				remaining--;
			}
		}

		if (remaining > 0 && part.childModels != null) {
			String cp = path + "/";
			for (int i = 0; i < part.childModels.size() && remaining > 0; i++) {
				ModelRenderer child = part.childModels.get(i);
				if (child != null) {
					remaining = renderMatching(child, cp + "#" + i, arrows, world, partialTicks, scale, remaining);
				}
			}
		}

		GlStateManager.popMatrix();
		return remaining;
	}

	private void drawEntry(BetterArrows112Client.Entry entry, World world, float partialTicks) {
		if (entry.boneLocalOffset == null || entry.boneLocalDirection == null) return;
		if (entry.lastRenderedPass == BetterArrows112Client.currentRenderPass) return;
		entry.lastRenderedPass = BetterArrows112Client.currentRenderPass;

		GlStateManager.pushMatrix();
		GlStateManager.translate(entry.boneLocalOffset.x, entry.boneLocalOffset.y, entry.boneLocalOffset.z);

		float[] mv = readModelView();
		float sx = (float) Math.sqrt(mv[0] * mv[0] + mv[1] * mv[1] + mv[2] * mv[2]);
		float sy = (float) Math.sqrt(mv[4] * mv[4] + mv[5] * mv[5] + mv[6] * mv[6]);
		float sz = (float) Math.sqrt(mv[8] * mv[8] + mv[9] * mv[9] + mv[10] * mv[10]);
		GlStateManager.scale(safeInv(sx), safeInv(sy), safeInv(sz));

		multiplyRotationFromPosX((float) entry.boneLocalDirection.x,
				(float) entry.boneLocalDirection.y,
				(float) entry.boneLocalDirection.z);

		EntityTippedArrow arrow = this.dummyArrow.get();
		if (arrow == null || arrow.world != world) {
			arrow = new EntityTippedArrow(world);
			this.dummyArrow = new WeakReference<>(arrow);
		}
		arrow.rotationYaw = 90.0F;
		arrow.prevRotationYaw = 90.0F;
		arrow.rotationPitch = 0.0F;
		arrow.prevRotationPitch = 0.0F;
		arrow.arrowShake = 0;
		this.renderer.getRenderManager().renderEntity(arrow, 0.0, 0.0, 0.0, 0.0F, partialTicks, false);

		GlStateManager.popMatrix();
	}

	private static final class Best {
		float score = Float.MAX_VALUE;
		float distSq = Float.MAX_VALUE;
		String partPath;
		Vec3d offsetBlocks;
		float[] poseMatrix;
	}

	private void resolve(BetterArrows112Client.Entry entry, List<ModelRenderer> roots, float[] baseMv,
			float[] viewMat, double rx, double ry, double rz, float bodyRot, float scale) {
		entry.resolveAttempts++;
		float yawDeltaRad = MathHelper.wrapDegrees(entry.hitBodyYaw - bodyRot) * ((float) Math.PI / 180.0F);
		Vec3d rotOff = entry.hitOffset.rotateYaw(yawDeltaRad);
		Vec3d rotDir = entry.hitDirection.rotateYaw(yawDeltaRad);

		float[] viewHit = transformPoint(viewMat, (float) (rx + rotOff.x), (float) (ry + rotOff.y), (float) (rz + rotOff.z));
		float[] viewDir = transformDir(viewMat, (float) rotDir.x, (float) rotDir.y, (float) rotDir.z);
		if (viewHit == null || viewDir == null) return;

		Best best = new Best();
		for (int i = 0; i < roots.size(); i++) {
			searchPart(roots.get(i), "/#" + i, baseMv, viewHit, viewDir, scale, best);
		}
		if (best.partPath == null || best.distSq > MAX_RESOLVE_DIST_SQ) return;

		float[] inv = invert(best.poseMatrix);
		if (inv == null) return;
		float[] ld = transformDir(inv, viewDir[0], viewDir[1], viewDir[2]);
		if (ld == null || best.offsetBlocks == null || best.offsetBlocks.length() > MAX_LOCAL_OFFSET_BLOCKS) return;

		entry.resolvedPartPath = best.partPath;
		entry.boneLocalOffset = best.offsetBlocks;
		entry.boneLocalDirection = new Vec3d(ld[0], ld[1], ld[2]).normalize();
		if (BetterArrows112Config.debugLogging) {
			BetterArrows112Mod.LOGGER.info("[stuck/1.12.2] part='{}' distSq={} offset={} dir={}",
					best.partPath, best.distSq, best.offsetBlocks, entry.boneLocalDirection);
		}
	}

	private static void searchPart(ModelRenderer part, String path, float[] parentMv,
			float[] viewHit, float[] viewDir, float scale, Best best) {
		if (part.isHidden || !part.showModel) return;
		float[] cur = multiply(parentMv, buildPartTransform(part, scale));

		if (part.cubeList != null && !part.cubeList.isEmpty()) {
			float[] inv = invert(cur);
			if (inv != null) {
				float[] lb = transformPoint(inv, viewHit[0], viewHit[1], viewHit[2]);
				if (lb != null) {
					float lx = lb[0] * PIXELS_PER_BLOCK;
					float ly = lb[1] * PIXELS_PER_BLOCK;
					float lz = lb[2] * PIXELS_PER_BLOCK;
					for (ModelBox box : part.cubeList) {
						scoreBox(box, path, lx, ly, lz, inv, viewDir, cur, best);
					}
				}
			}
		}

		if (part.childModels != null) {
			String cp = path + "/";
			for (int i = 0; i < part.childModels.size(); i++) {
				ModelRenderer child = part.childModels.get(i);
				if (child != null) {
					searchPart(child, cp + "#" + i, cur, viewHit, viewDir, scale, best);
				}
			}
		}
	}

	private static void scoreBox(ModelBox box, String path, float lx, float ly, float lz,
			float[] inv, float[] viewDir, float[] cur, Best best) {
		float minX = Math.min(box.posX1, box.posX2), maxX = Math.max(box.posX1, box.posX2);
		float minY = Math.min(box.posY1, box.posY2), maxY = Math.max(box.posY1, box.posY2);
		float minZ = Math.min(box.posZ1, box.posZ2), maxZ = Math.max(box.posZ1, box.posZ2);

		float cx = clamp(lx, minX, maxX);
		float cy = clamp(ly, minY, maxY);
		float cz = clamp(lz, minZ, maxZ);
		float dx = lx - cx, dy = ly - cy, dz = lz - cz;
		float distSq = dx * dx + dy * dy + dz * dz;
		if (!Float.isFinite(distSq) || distSq > MAX_RESOLVE_DIST_SQ) return;

		int depth = 0;
		for (int i = 0; i < path.length(); i++) if (path.charAt(i) == '/') depth++;
		float score = distSq + DEPTH_PENALTY * depth;
		if (score >= best.score) return;

		float fx = cx, fy = cy, fz = cz;
		float[] dl = transformDir(inv, viewDir[0], viewDir[1], viewDir[2]);
		if (dl != null) {
			float[] onPath = distSq == 0.0F
					? rayBox(lx, ly, lz, -dl[0], -dl[1], -dl[2], minX, maxX, minY, maxY, minZ, maxZ, true)
					: rayBox(lx, ly, lz, dl[0], dl[1], dl[2], minX, maxX, minY, maxY, minZ, maxZ, false);
			if (onPath != null) { fx = onPath[0]; fy = onPath[1]; fz = onPath[2]; }
		}

		best.score = score;
		best.distSq = distSq;
		best.partPath = path;
		best.offsetBlocks = new Vec3d(fx / PIXELS_PER_BLOCK, fy / PIXELS_PER_BLOCK, fz / PIXELS_PER_BLOCK);
		best.poseMatrix = cur;
	}

	private static void applyPartTransformGL(ModelRenderer part, float scale) {
		if (part.offsetX != 0.0F || part.offsetY != 0.0F || part.offsetZ != 0.0F) {
			GlStateManager.translate(part.offsetX, part.offsetY, part.offsetZ);
		}
		GlStateManager.translate(part.rotationPointX * scale, part.rotationPointY * scale, part.rotationPointZ * scale);
		if (part.rotateAngleZ != 0.0F) GlStateManager.rotate(part.rotateAngleZ * (180.0F / (float) Math.PI), 0.0F, 0.0F, 1.0F);
		if (part.rotateAngleY != 0.0F) GlStateManager.rotate(part.rotateAngleY * (180.0F / (float) Math.PI), 0.0F, 1.0F, 0.0F);
		if (part.rotateAngleX != 0.0F) GlStateManager.rotate(part.rotateAngleX * (180.0F / (float) Math.PI), 1.0F, 0.0F, 0.0F);
	}

	private static float[] buildPartTransform(ModelRenderer part, float scale) {
		float tx = part.offsetX + part.rotationPointX * scale;
		float ty = part.offsetY + part.rotationPointY * scale;
		float tz = part.offsetZ + part.rotationPointZ * scale;
		float cx = (float) Math.cos(part.rotateAngleX), sx = (float) Math.sin(part.rotateAngleX);
		float cy = (float) Math.cos(part.rotateAngleY), sy = (float) Math.sin(part.rotateAngleY);
		float cz = (float) Math.cos(part.rotateAngleZ), sz = (float) Math.sin(part.rotateAngleZ);
		// R = Rz * Ry * Rx (column-major)
		float r00 = cz * cy;
		float r10 = sz * cy;
		float r20 = -sy;
		float r01 = cz * sy * sx - sz * cx;
		float r11 = sz * sy * sx + cz * cx;
		float r21 = cy * sx;
		float r02 = cz * sy * cx + sz * sx;
		float r12 = sz * sy * cx - cz * sx;
		float r22 = cy * cx;
		return new float[] {
				r00, r10, r20, 0.0F,
				r01, r11, r21, 0.0F,
				r02, r12, r22, 0.0F,
				tx,  ty,  tz,  1.0F
		};
	}

	private static void multiplyRotationFromPosX(float dx, float dy, float dz) {
		float lenSq = dx * dx + dy * dy + dz * dz;
		float nx = 1.0F, ny = 0.0F, nz = 0.0F;
		if (Float.isFinite(lenSq) && lenSq > 1.0E-12F) {
			float inv = (float) (1.0 / Math.sqrt(lenSq));
			nx = dx * inv; ny = dy * inv; nz = dz * inv;
		}
		float qx = 0.0F, qy, qz, qw;
		if (nx > -0.999999F) {
			float s = (float) Math.sqrt(2.0 * (1.0 + nx));
			float invS = 1.0F / s;
			qy = -nz * invS;
			qz = ny * invS;
			qw = 0.5F * s;
		} else {
			qy = 1.0F; qz = 0.0F; qw = 0.0F;
		}
		float xx = qx * qx, yy = qy * qy, zz = qz * qz;
		float xy = qx * qy, xz = qx * qz, yz = qy * qz;
		float wx = qw * qx, wy = qw * qy, wz = qw * qz;
		ROT_BUF.clear();
		ROT_BUF.put(1 - 2 * (yy + zz)).put(2 * (xy + wz)).put(2 * (xz - wy)).put(0);
		ROT_BUF.put(2 * (xy - wz)).put(1 - 2 * (xx + zz)).put(2 * (yz + wx)).put(0);
		ROT_BUF.put(2 * (xz + wy)).put(2 * (yz - wx)).put(1 - 2 * (xx + yy)).put(0);
		ROT_BUF.put(0).put(0).put(0).put(1);
		ROT_BUF.flip();
		GlStateManager.multMatrix(ROT_BUF);
	}

	private static float[] readModelView() {
		GL_BUF.clear();
		GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, GL_BUF);
		float[] arr = new float[16];
		GL_BUF.get(arr);
		return arr;
	}

	private static float[] multiply(float[] a, float[] b) {
		float[] r = new float[16];
		for (int c = 0; c < 4; c++) {
			for (int row = 0; row < 4; row++) {
				r[c * 4 + row] = a[row] * b[c * 4]
						+ a[4 + row] * b[c * 4 + 1]
						+ a[8 + row] * b[c * 4 + 2]
						+ a[12 + row] * b[c * 4 + 3];
			}
		}
		return r;
	}

	private static float[] invert(float[] a) {
		float[] inv = new float[16];
		inv[0] = a[5]*a[10]*a[15] - a[5]*a[11]*a[14] - a[9]*a[6]*a[15] + a[9]*a[7]*a[14] + a[13]*a[6]*a[11] - a[13]*a[7]*a[10];
		inv[4] = -a[4]*a[10]*a[15] + a[4]*a[11]*a[14] + a[8]*a[6]*a[15] - a[8]*a[7]*a[14] - a[12]*a[6]*a[11] + a[12]*a[7]*a[10];
		inv[8] = a[4]*a[9]*a[15] - a[4]*a[11]*a[13] - a[8]*a[5]*a[15] + a[8]*a[7]*a[13] + a[12]*a[5]*a[11] - a[12]*a[7]*a[9];
		inv[12] = -a[4]*a[9]*a[14] + a[4]*a[10]*a[13] + a[8]*a[5]*a[14] - a[8]*a[6]*a[13] - a[12]*a[5]*a[10] + a[12]*a[6]*a[9];
		inv[1] = -a[1]*a[10]*a[15] + a[1]*a[11]*a[14] + a[9]*a[2]*a[15] - a[9]*a[3]*a[14] - a[13]*a[2]*a[11] + a[13]*a[3]*a[10];
		inv[5] = a[0]*a[10]*a[15] - a[0]*a[11]*a[14] - a[8]*a[2]*a[15] + a[8]*a[3]*a[14] + a[12]*a[2]*a[11] - a[12]*a[3]*a[10];
		inv[9] = -a[0]*a[9]*a[15] + a[0]*a[11]*a[13] + a[8]*a[1]*a[15] - a[8]*a[3]*a[13] - a[12]*a[1]*a[11] + a[12]*a[3]*a[9];
		inv[13] = a[0]*a[9]*a[14] - a[0]*a[10]*a[13] - a[8]*a[1]*a[14] + a[8]*a[2]*a[13] + a[12]*a[1]*a[10] - a[12]*a[2]*a[9];
		inv[2] = a[1]*a[6]*a[15] - a[1]*a[7]*a[14] - a[5]*a[2]*a[15] + a[5]*a[3]*a[14] + a[13]*a[2]*a[7] - a[13]*a[3]*a[6];
		inv[6] = -a[0]*a[6]*a[15] + a[0]*a[7]*a[14] + a[4]*a[2]*a[15] - a[4]*a[3]*a[14] - a[12]*a[2]*a[7] + a[12]*a[3]*a[6];
		inv[10] = a[0]*a[5]*a[15] - a[0]*a[7]*a[13] - a[4]*a[1]*a[15] + a[4]*a[3]*a[13] + a[12]*a[1]*a[7] - a[12]*a[3]*a[5];
		inv[14] = -a[0]*a[5]*a[14] + a[0]*a[6]*a[13] + a[4]*a[1]*a[14] - a[4]*a[2]*a[13] - a[12]*a[1]*a[6] + a[12]*a[2]*a[5];
		inv[3] = -a[1]*a[6]*a[11] + a[1]*a[7]*a[10] + a[5]*a[2]*a[11] - a[5]*a[3]*a[10] - a[9]*a[2]*a[7] + a[9]*a[3]*a[6];
		inv[7] = a[0]*a[6]*a[11] - a[0]*a[7]*a[10] - a[4]*a[2]*a[11] + a[4]*a[3]*a[10] + a[8]*a[2]*a[7] - a[8]*a[3]*a[6];
		inv[11] = -a[0]*a[5]*a[11] + a[0]*a[7]*a[9] + a[4]*a[1]*a[11] - a[4]*a[3]*a[9] - a[8]*a[1]*a[7] + a[8]*a[3]*a[5];
		inv[15] = a[0]*a[5]*a[10] - a[0]*a[6]*a[9] - a[4]*a[1]*a[10] + a[4]*a[2]*a[9] + a[8]*a[1]*a[6] - a[8]*a[2]*a[5];
		float det = a[0]*inv[0] + a[1]*inv[4] + a[2]*inv[8] + a[3]*inv[12];
		if (!Float.isFinite(det) || Math.abs(det) < 1.0E-12F) return null;
		float invDet = 1.0F / det;
		for (int i = 0; i < 16; i++) {
			inv[i] *= invDet;
			if (!Float.isFinite(inv[i])) return null;
		}
		return inv;
	}

	private static float[] transformPoint(float[] a, float x, float y, float z) {
		float rx = a[0]*x + a[4]*y + a[8]*z + a[12];
		float ry = a[1]*x + a[5]*y + a[9]*z + a[13];
		float rz = a[2]*x + a[6]*y + a[10]*z + a[14];
		return (Float.isFinite(rx) && Float.isFinite(ry) && Float.isFinite(rz)) ? new float[]{rx, ry, rz} : null;
	}

	private static float[] transformDir(float[] a, float x, float y, float z) {
		float rx = a[0]*x + a[4]*y + a[8]*z;
		float ry = a[1]*x + a[5]*y + a[9]*z;
		float rz = a[2]*x + a[6]*y + a[10]*z;
		return (Float.isFinite(rx) && Float.isFinite(ry) && Float.isFinite(rz)) ? new float[]{rx, ry, rz} : null;
	}

	private static float[] rayBox(float px, float py, float pz, float dx, float dy, float dz,
			float minX, float maxX, float minY, float maxY, float minZ, float maxZ, boolean useExit) {
		float tMin = Float.NEGATIVE_INFINITY, tMax = Float.POSITIVE_INFINITY;
		if (Math.abs(dx) > 1.0E-6F) {
			float t1 = (minX - px) / dx, t2 = (maxX - px) / dx;
			tMin = Math.max(tMin, Math.min(t1, t2)); tMax = Math.min(tMax, Math.max(t1, t2));
		} else if (px < minX || px > maxX) return null;
		if (Math.abs(dy) > 1.0E-6F) {
			float t1 = (minY - py) / dy, t2 = (maxY - py) / dy;
			tMin = Math.max(tMin, Math.min(t1, t2)); tMax = Math.min(tMax, Math.max(t1, t2));
		} else if (py < minY || py > maxY) return null;
		if (Math.abs(dz) > 1.0E-6F) {
			float t1 = (minZ - pz) / dz, t2 = (maxZ - pz) / dz;
			tMin = Math.max(tMin, Math.min(t1, t2)); tMax = Math.min(tMax, Math.max(t1, t2));
		} else if (pz < minZ || pz > maxZ) return null;
		float t = useExit ? tMax : tMin;
		if (tMax < 0.0F || tMin > tMax || !Float.isFinite(t)) return null;
		t = Math.max(t, 0.0F);
		return new float[] { px + dx * t, py + dy * t, pz + dz * t };
	}

	private static float lerpRot(float prev, float cur, float pt) {
		float d = cur - prev;
		while (d < -180.0F) d += 360.0F;
		while (d >= 180.0F) d -= 360.0F;
		return prev + pt * d;
	}

	private static float safeInv(float s) {
		return Float.isFinite(s) && s != 0.0F ? 1.0F / s : 1.0F;
	}

	private static float clamp(float v, float min, float max) {
		return v < min ? min : (v > max ? max : v);
	}

	@Override
	public boolean shouldCombineTextures() {
		return false;
	}
}
