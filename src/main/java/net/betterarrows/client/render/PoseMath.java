package net.betterarrows.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
//? if >=1.20.1 {
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;
//? } else {
/*import com.mojang.math.Quaternion;
import java.nio.FloatBuffer;
*///? }

/**
 * Version-agnostic 4x4 matrix and quaternion operations for {@link StuckArrowCore}.
 *
 * <p>Delegates directly to JOML on 1.20.1+ and uses column-major {@code float[16]} math (matching
 * {@code com.mojang.math.Matrix4f#store(FloatBuffer)}) on 1.16.5-1.19.2 where JOML is absent.
 */
public final class PoseMath {
	private PoseMath() {
	}

	public static void rotateFromPosX(PoseStack poseStack, float dx, float dy, float dz) {
		float lenSq = dx * dx + dy * dy + dz * dz;
		float nx;
		float ny;
		float nz;
		if (Float.isFinite(lenSq) && lenSq > 1.0E-12F) {
			float inv = (float) (1.0 / Math.sqrt(lenSq));
			nx = dx * inv;
			ny = dy * inv;
			nz = dz * inv;
		} else {
			nx = 1.0F;
			ny = 0.0F;
			nz = 0.0F;
		}
		//? if >=26.3 {
		/*poseStack.rotate(new Quaternionf().rotationTo(1.0F, 0.0F, 0.0F, nx, ny, nz));
		*///? } else if >=1.20.1 {
		poseStack.mulPose(new Quaternionf().rotationTo(1.0F, 0.0F, 0.0F, nx, ny, nz));
		//? } else {
		/*// Shortest-arc unit quaternion rotating (1, 0, 0) onto (nx, ny, nz).
		// dot = nx; cross = (1,0,0) x (nx,ny,nz) = (0, -nz, ny).
		float qx;
		float qy;
		float qz;
		float qw;
		if (nx > -0.999999F) {
			float s = (float) Math.sqrt(2.0 * (1.0 + nx));
			float invS = 1.0F / s;
			qx = 0.0F;
			qy = -nz * invS;
			qz = ny * invS;
			qw = 0.5F * s;
		} else {
			// Anti-parallel (-1, 0, 0): 180-degree rotation around +Y.
			qx = 0.0F;
			qy = 1.0F;
			qz = 0.0F;
			qw = 0.0F;
		}
		poseStack.mulPose(new Quaternion(qx, qy, qz, qw));
		*///? }
	}

	public static final class Mat4 {
		//? if >=1.20.1 {
		private final Matrix4f m;

		private Mat4(Matrix4f m) {
			this.m = m;
		}

		public static Mat4 from(PoseStack.Pose pose) {
			return new Mat4(new Matrix4f(pose.pose()));
		}

		public Mat4 copy() {
			return new Mat4(new Matrix4f(this.m));
		}

		public Mat4 invert() {
			Matrix4f inv = new Matrix4f(this.m).invert();
			return inv.isFinite() ? new Mat4(inv) : null;
		}

		public boolean isUntransformed() {
			return isNear(m.m00(), 1.0F) && isNear(m.m11(), 1.0F) && isNear(m.m22(), 1.0F) && isNear(m.m33(), 1.0F)
					&& isNear(m.m01(), 0.0F) && isNear(m.m02(), 0.0F) && isNear(m.m03(), 0.0F)
					&& isNear(m.m10(), 0.0F) && isNear(m.m12(), 0.0F) && isNear(m.m13(), 0.0F)
					&& isNear(m.m20(), 0.0F) && isNear(m.m21(), 0.0F) && isNear(m.m23(), 0.0F)
					&& isNear(m.m30(), 0.0F) && isNear(m.m31(), 0.0F) && isNear(m.m32(), 0.0F);
		}

		public boolean isPureRotation() {
			if (!isNear(m.m30(), 0.0F) || !isNear(m.m31(), 0.0F) || !isNear(m.m32(), 0.0F) || !isNear(m.m33(), 1.0F)
					|| !isNear(m.m03(), 0.0F) || !isNear(m.m13(), 0.0F) || !isNear(m.m23(), 0.0F)) {
				return false;
			}
			float c0 = m.m00() * m.m00() + m.m01() * m.m01() + m.m02() * m.m02();
			float c1 = m.m10() * m.m10() + m.m11() * m.m11() + m.m12() * m.m12();
			float c2 = m.m20() * m.m20() + m.m21() * m.m21() + m.m22() * m.m22();
			float d01 = m.m00() * m.m10() + m.m01() * m.m11() + m.m02() * m.m12();
			float d02 = m.m00() * m.m20() + m.m01() * m.m21() + m.m02() * m.m22();
			float d12 = m.m10() * m.m20() + m.m11() * m.m21() + m.m12() * m.m22();
			return Math.abs(c0 - 1.0F) < 1.0E-3F && Math.abs(c1 - 1.0F) < 1.0E-3F && Math.abs(c2 - 1.0F) < 1.0E-3F
					&& Math.abs(d01) < 1.0E-3F && Math.abs(d02) < 1.0E-3F && Math.abs(d12) < 1.0E-3F;
		}

		public float[] transformPoint(float x, float y, float z) {
			Vector4f v = this.m.transform(new Vector4f(x, y, z, 1.0F));
			if (!v.isFinite()) {
				return null;
			}
			return new float[] { v.x(), v.y(), v.z() };
		}

		public float[] transformDir(float x, float y, float z) {
			Vector4f v = this.m.transform(new Vector4f(x, y, z, 0.0F));
			if (!v.isFinite()) {
				return null;
			}
			return new float[] { v.x(), v.y(), v.z() };
		}

		public float[] getScale() {
			Vector3f s = new Vector3f();
			this.m.getScale(s);
			return new float[] { s.x, s.y, s.z };
		}
		//? } else {
		/*// Column-major 4x4 matrix: element (row r, col c) is at index c * 4 + r.
		// Matches com.mojang.math.Matrix4f#store(FloatBuffer) (verified via javap -c: bufferIndex(r,c) = c*4+r).
		private final float[] m;

		private Mat4(float[] m) {
			this.m = m;
		}

		public static Mat4 from(PoseStack.Pose pose) {
			float[] arr = new float[16];
			pose.pose().store(FloatBuffer.wrap(arr));
			return new Mat4(arr);
		}

		public Mat4 copy() {
			float[] arr = new float[16];
			System.arraycopy(this.m, 0, arr, 0, 16);
			return new Mat4(arr);
		}

		public Mat4 invert() {
			float[] a = this.m;
			float[] inv = new float[16];
			inv[0] = a[5] * a[10] * a[15] - a[5] * a[11] * a[14] - a[9] * a[6] * a[15]
					+ a[9] * a[7] * a[14] + a[13] * a[6] * a[11] - a[13] * a[7] * a[10];
			inv[4] = -a[4] * a[10] * a[15] + a[4] * a[11] * a[14] + a[8] * a[6] * a[15]
					- a[8] * a[7] * a[14] - a[12] * a[6] * a[11] + a[12] * a[7] * a[10];
			inv[8] = a[4] * a[9] * a[15] - a[4] * a[11] * a[13] - a[8] * a[5] * a[15]
					+ a[8] * a[7] * a[13] + a[12] * a[5] * a[11] - a[12] * a[7] * a[9];
			inv[12] = -a[4] * a[9] * a[14] + a[4] * a[10] * a[13] + a[8] * a[5] * a[14]
					- a[8] * a[6] * a[13] - a[12] * a[5] * a[10] + a[12] * a[6] * a[9];

			inv[1] = -a[1] * a[10] * a[15] + a[1] * a[11] * a[14] + a[9] * a[2] * a[15]
					- a[9] * a[3] * a[14] - a[13] * a[2] * a[11] + a[13] * a[3] * a[10];
			inv[5] = a[0] * a[10] * a[15] - a[0] * a[11] * a[14] - a[8] * a[2] * a[15]
					+ a[8] * a[3] * a[14] + a[12] * a[2] * a[11] - a[12] * a[3] * a[10];
			inv[9] = -a[0] * a[9] * a[15] + a[0] * a[11] * a[13] + a[8] * a[1] * a[15]
					- a[8] * a[3] * a[13] - a[12] * a[1] * a[11] + a[12] * a[3] * a[9];
			inv[13] = a[0] * a[9] * a[14] - a[0] * a[10] * a[13] - a[8] * a[1] * a[14]
					+ a[8] * a[2] * a[13] + a[12] * a[1] * a[10] - a[12] * a[2] * a[9];

			inv[2] = a[1] * a[6] * a[15] - a[1] * a[7] * a[14] - a[5] * a[2] * a[15]
					+ a[5] * a[3] * a[14] + a[13] * a[2] * a[7] - a[13] * a[3] * a[6];
			inv[6] = -a[0] * a[6] * a[15] + a[0] * a[7] * a[14] + a[4] * a[2] * a[15]
					- a[4] * a[3] * a[14] - a[12] * a[2] * a[7] + a[12] * a[3] * a[6];
			inv[10] = a[0] * a[5] * a[15] - a[0] * a[7] * a[13] - a[4] * a[1] * a[15]
					+ a[4] * a[3] * a[13] + a[12] * a[1] * a[7] - a[12] * a[3] * a[5];
			inv[14] = -a[0] * a[5] * a[14] + a[0] * a[6] * a[13] + a[4] * a[1] * a[14]
					- a[4] * a[2] * a[13] - a[12] * a[1] * a[6] + a[12] * a[2] * a[5];

			inv[3] = -a[1] * a[6] * a[11] + a[1] * a[7] * a[10] + a[5] * a[2] * a[11]
					- a[5] * a[3] * a[10] - a[9] * a[2] * a[7] + a[9] * a[3] * a[6];
			inv[7] = a[0] * a[6] * a[11] - a[0] * a[7] * a[10] - a[4] * a[2] * a[11]
					+ a[4] * a[3] * a[10] + a[8] * a[2] * a[7] - a[8] * a[3] * a[6];
			inv[11] = -a[0] * a[5] * a[11] + a[0] * a[7] * a[9] + a[4] * a[1] * a[11]
					- a[4] * a[3] * a[9] - a[8] * a[1] * a[7] + a[8] * a[3] * a[5];
			inv[15] = a[0] * a[5] * a[10] - a[0] * a[6] * a[9] - a[4] * a[1] * a[10]
					+ a[4] * a[2] * a[9] + a[8] * a[1] * a[6] - a[8] * a[2] * a[5];

			float det = a[0] * inv[0] + a[1] * inv[4] + a[2] * inv[8] + a[3] * inv[12];
			if (!Float.isFinite(det) || Math.abs(det) < 1.0E-12F) {
				return null;
			}
			float invDet = 1.0F / det;
			for (int i = 0; i < 16; i++) {
				inv[i] *= invDet;
				if (!Float.isFinite(inv[i])) {
					return null;
				}
			}
			return new Mat4(inv);
		}

		public boolean isUntransformed() {
			float[] a = this.m;
			return isNear(a[0], 1.0F) && isNear(a[5], 1.0F) && isNear(a[10], 1.0F) && isNear(a[15], 1.0F)
					&& isNear(a[1], 0.0F) && isNear(a[2], 0.0F) && isNear(a[3], 0.0F)
					&& isNear(a[4], 0.0F) && isNear(a[6], 0.0F) && isNear(a[7], 0.0F)
					&& isNear(a[8], 0.0F) && isNear(a[9], 0.0F) && isNear(a[11], 0.0F)
					&& isNear(a[12], 0.0F) && isNear(a[13], 0.0F) && isNear(a[14], 0.0F);
		}

		public boolean isPureRotation() {
			float[] a = this.m;
			if (!isNear(a[12], 0.0F) || !isNear(a[13], 0.0F) || !isNear(a[14], 0.0F) || !isNear(a[15], 1.0F)
					|| !isNear(a[3], 0.0F) || !isNear(a[7], 0.0F) || !isNear(a[11], 0.0F)) {
				return false;
			}
			float c0 = a[0] * a[0] + a[1] * a[1] + a[2] * a[2];
			float c1 = a[4] * a[4] + a[5] * a[5] + a[6] * a[6];
			float c2 = a[8] * a[8] + a[9] * a[9] + a[10] * a[10];
			float d01 = a[0] * a[4] + a[1] * a[5] + a[2] * a[6];
			float d02 = a[0] * a[8] + a[1] * a[9] + a[2] * a[10];
			float d12 = a[4] * a[8] + a[5] * a[9] + a[6] * a[10];
			return Math.abs(c0 - 1.0F) < 1.0E-3F && Math.abs(c1 - 1.0F) < 1.0E-3F && Math.abs(c2 - 1.0F) < 1.0E-3F
					&& Math.abs(d01) < 1.0E-3F && Math.abs(d02) < 1.0E-3F && Math.abs(d12) < 1.0E-3F;
		}

		public float[] transformPoint(float x, float y, float z) {
			float[] a = this.m;
			float rx = a[0] * x + a[4] * y + a[8] * z + a[12];
			float ry = a[1] * x + a[5] * y + a[9] * z + a[13];
			float rz = a[2] * x + a[6] * y + a[10] * z + a[14];
			if (!Float.isFinite(rx) || !Float.isFinite(ry) || !Float.isFinite(rz)) {
				return null;
			}
			return new float[] { rx, ry, rz };
		}

		public float[] transformDir(float x, float y, float z) {
			float[] a = this.m;
			float rx = a[0] * x + a[4] * y + a[8] * z;
			float ry = a[1] * x + a[5] * y + a[9] * z;
			float rz = a[2] * x + a[6] * y + a[10] * z;
			if (!Float.isFinite(rx) || !Float.isFinite(ry) || !Float.isFinite(rz)) {
				return null;
			}
			return new float[] { rx, ry, rz };
		}

		public float[] getScale() {
			float[] a = this.m;
			float sx = (float) Math.sqrt(a[0] * a[0] + a[1] * a[1] + a[2] * a[2]);
			float sy = (float) Math.sqrt(a[4] * a[4] + a[5] * a[5] + a[6] * a[6]);
			float sz = (float) Math.sqrt(a[8] * a[8] + a[9] * a[9] + a[10] * a[10]);
			return new float[] { sx, sy, sz };
		}
		*///? }

		private static boolean isNear(float value, float expected) {
			return Math.abs(value - expected) <= 1.0E-5F;
		}
	}
}
