package net.betterarrows.forge116.client;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.betterarrows.config.BetterArrowsConfig;
import net.betterarrows.forge116.BetterArrowsForge116;
import net.betterarrows.forge116.mixin.AgeableModel116Accessor;
import net.betterarrows.forge116.mixin.LlamaModel116Accessor;
import net.betterarrows.forge116.mixin.ModelRenderer116Accessor;
import net.betterarrows.forge116.mixin.RabbitModel116Accessor;
import net.betterarrows.forge116.mixin.TurtleModel116Accessor;
import net.minecraft.block.BlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.DialogTexts;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.AbstractSlider;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.client.renderer.entity.IEntityRenderer;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.client.renderer.entity.model.AgeableModel;
import net.minecraft.client.renderer.entity.model.BipedModel;
import net.minecraft.client.renderer.entity.model.EntityModel;
import net.minecraft.client.renderer.entity.model.LlamaModel;
import net.minecraft.client.renderer.entity.model.PlayerModel;
import net.minecraft.client.renderer.entity.model.RabbitModel;
import net.minecraft.client.renderer.entity.model.SegmentedModel;
import net.minecraft.client.renderer.entity.model.TurtleModel;
import net.minecraft.client.renderer.model.ModelRenderer;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.AbstractArrowEntity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.particles.BlockParticleData;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.util.Direction;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Quaternion;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.World;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityLeaveWorldEvent;
import net.minecraftforge.fml.ExtensionPoint;
import net.minecraftforge.fml.ModLoadingContext;

import java.lang.ref.WeakReference;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

public final class StuckArrowClient116 {
	private static final float PIXELS_PER_BLOCK = 16.0F;
	private static final float MAX_RESOLVE_DIST_SQ = 144.0F;
	private static final float DEPTH_PENALTY = 4.0F;
	private static final double MAX_LOCAL_OFFSET_BLOCKS = 16.0;
	private static final int MAX_RESOLVES_PER_FRAME = 4;
	private static final int MAX_RESOLVE_ATTEMPTS = 120;
	private static final long TRIM_GRACE_NANOS = 2_000_000_000L;
	private static final int MAX_UNWIND = 64;

	private static boolean seenLevelEntitySubmit;
	private static boolean insideLevelEntitySubmit;
	private static Vector3d entitySubmitCameraPos = Vector3d.ZERO;
	private static Mat4 entitySubmitBasePose;
	private static long passCounter;

	private static final Map<Integer, Target> BY_TARGET = new HashMap<>();
	private static final AtomicLong CLIENT_PREDICTED_IDS = new AtomicLong(-1L);
	private static volatile boolean serverSyncedThisSession;

	private static final Map<Integer, TrackedArrow> TRACKED_ARROWS = new HashMap<>();
	private static final Map<Integer, Integer> OBSERVED_ARROW_COUNTS = new HashMap<>();
	private static long clientTick;

	private StuckArrowClient116() {
	}

	public static void initClient() {
		BetterArrowsForge116.clientPacketHandler = StuckArrowClient116::onArrowStuck;
		BetterArrowsForge116.clientBlockImpactHandler = StuckArrowClient116::onClientBlockImpact;
		ModLoadingContext.get().registerExtensionPoint(ExtensionPoint.CONFIGGUIFACTORY,
				() -> (mc, parent) -> new NativeConfigScreen116(parent, 0));
		MinecraftForge.EVENT_BUS.addListener((EntityLeaveWorldEvent event) -> {
			if (event.getWorld().isClientSide) {
				Entity e = event.getEntity();
				if (e instanceof LivingEntity) {
					BY_TARGET.remove(e.getId());
					OBSERVED_ARROW_COUNTS.remove(e.getId());
				} else if (e instanceof AbstractArrowEntity) {
					onArrowUnload((AbstractArrowEntity) e);
				}
			}
		});
		MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent event) -> {
			if (event.phase == TickEvent.Phase.END) {
				onClientTick(Minecraft.getInstance());
			}
		});
		MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggedOutEvent event) -> {
			BY_TARGET.clear();
			serverSyncedThisSession = false;
			TRACKED_ARROWS.clear();
			OBSERVED_ARROW_COUNTS.clear();
			clientTick = 0L;
		});
	}

	public interface RenderAccess {
		List<Entry> betterArrows$getStuckArrows();
		void betterArrows$setStuckArrows(List<Entry> arrows);
		long betterArrows$getRenderPass();
		void betterArrows$setRenderPass(long pass);
	}

	public static final class Entry {
		public final long hitId;
		public final Vector3d hitOffset;
		public final Vector3d hitDirection;
		public final float hitBodyYaw;
		public String resolvedPartPath;
		public int resolvedCubeIndex = -1;
		public Vector3d boneLocalOffset;
		public Vector3d boneLocalDirection;
		public int resolveAttempts;
		public long lastRenderedPass = Long.MIN_VALUE;
		public final boolean clientPredicted;
		private final long arrivalNanos = System.nanoTime();

		Entry(long hitId, Vector3d hitOffset, Vector3d hitDirection, float hitBodyYaw, boolean clientPredicted) {
			this.hitId = hitId;
			this.hitOffset = hitOffset;
			this.hitDirection = hitDirection;
			this.hitBodyYaw = hitBodyYaw;
			this.clientPredicted = clientPredicted;
		}

		public boolean isResolved() {
			return resolvedPartPath != null && boneLocalOffset != null && boneLocalDirection != null;
		}

		public boolean givenUp() {
			return resolveAttempts >= MAX_RESOLVE_ATTEMPTS;
		}
	}

	private static final class Target {
		final List<Entry> entries = new ArrayList<>();
		int highWaterArrowCount = -1;
	}

	private static final class TrackedArrow {
		Vector3d prevPos;
		Vector3d pos;
		Vector3d velocity;
		long lastActiveTick;
		long unloadedTick = -1L;
		boolean consumed;

		TrackedArrow(Vector3d prevPos, Vector3d pos, Vector3d velocity, long tick) {
			this.prevPos = prevPos;
			this.pos = pos;
			this.velocity = velocity;
			this.lastActiveTick = tick;
		}
	}

	public static void beginLevelEntitySubmit(double cx, double cy, double cz, MatrixStack.Entry pose) {
		Mat4 base = Mat4.from(pose);
		if (base.isPureRotation()) {
			seenLevelEntitySubmit = true;
			insideLevelEntitySubmit = true;
			entitySubmitBasePose = base;
			if (entitySubmitCameraPos.x != cx || entitySubmitCameraPos.y != cy || entitySubmitCameraPos.z != cz) {
				entitySubmitCameraPos = new Vector3d(cx, cy, cz);
			}
		} else {
			insideLevelEntitySubmit = false;
			entitySubmitBasePose = null;
		}
	}

	public static void endLevelEntitySubmit() {
		insideLevelEntitySubmit = false;
		entitySubmitBasePose = null;
	}

	public static long nextRenderPass() {
		return ++passCounter;
	}

	private static boolean hasServerMod() {
		if (serverSyncedThisSession) return true;
		Minecraft mc = Minecraft.getInstance();
		if (mc.hasSingleplayerServer()) return true;
		return mc.getConnection() != null && BetterArrowsForge116.CHANNEL.isRemotePresent(mc.getConnection().getConnection());
	}

	private static void onArrowStuck(BetterArrowsForge116.ArrowStuckPacket pkt) {
		serverSyncedThisSession = true;
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || !isFinite(pkt.hitOffset) || !isFinite(pkt.hitDirection) || !Float.isFinite(pkt.hitBodyYaw)) {
			return;
		}
		if (!(mc.level.getEntity(pkt.targetEntityId) instanceof LivingEntity)) {
			return;
		}
		Target target = BY_TARGET.computeIfAbsent(pkt.targetEntityId, id -> new Target());
		for (Entry e : target.entries) {
			if (e.hitId == pkt.hitId) return;
		}
		long now = System.nanoTime();
		for (int i = target.entries.size() - 1; i >= 0; i--) {
			Entry e = target.entries.get(i);
			if (e.clientPredicted && (now - e.arrivalNanos) < TRIM_GRACE_NANOS) {
				target.entries.remove(i);
				break;
			}
		}
		target.entries.add(new Entry(pkt.hitId, pkt.hitOffset, pkt.hitDirection, pkt.hitBodyYaw, false));
		trimOldest(target, BetterArrowsForge116.MAX_STUCK_ARROWS);
	}

	public static List<Entry> getForRender(int entityId, int arrowCount) {
		Target target = BY_TARGET.get(entityId);
		if (target == null) return Collections.emptyList();
		if (target.highWaterArrowCount >= 0 && arrowCount < target.highWaterArrowCount) {
			int excess = target.entries.size() - Math.max(arrowCount, 0);
			long now = System.nanoTime();
			int i = 0;
			while (excess > 0 && i < target.entries.size()) {
				if (now - target.entries.get(i).arrivalNanos >= TRIM_GRACE_NANOS) {
					target.entries.remove(i);
					excess--;
				} else {
					i++;
				}
			}
		}
		target.highWaterArrowCount = Math.max(target.highWaterArrowCount, arrowCount);
		trimOldest(target, BetterArrowsForge116.MAX_STUCK_ARROWS);
		if (target.entries.isEmpty()) {
			BY_TARGET.remove(entityId);
			return Collections.emptyList();
		}
		return target.entries;
	}

	private static void trimOldest(Target t, int keep) {
		int excess = t.entries.size() - Math.max(keep, 0);
		for (int i = 0; i < excess; i++) t.entries.remove(0);
	}

	private static boolean isFinite(Vector3d v) {
		return Double.isFinite(v.x) && Double.isFinite(v.y) && Double.isFinite(v.z);
	}

	private static void onClientTick(Minecraft mc) {
		ClientWorld level = mc.level;
		if (level == null || hasServerMod()) {
			if (!TRACKED_ARROWS.isEmpty() || !OBSERVED_ARROW_COUNTS.isEmpty()) {
				TRACKED_ARROWS.clear();
				OBSERVED_ARROW_COUNTS.clear();
				clientTick = 0L;
			}
			return;
		}
		if (!BetterArrowsConfig.get().stuckArrows.enabled) return;
		clientTick++;
		try {
			for (Entity e : level.entitiesForRendering()) {
				if (e instanceof AbstractArrowEntity) {
					AbstractArrowEntity a = (AbstractArrowEntity) e;
					Vector3d pos = a.position();
					Vector3d vel = a.getDeltaMovement();
					TrackedArrow ex = TRACKED_ARROWS.get(a.getId());
					if (ex == null) {
						if (vel.lengthSqr() > 1.0E-4) {
							TRACKED_ARROWS.put(a.getId(), new TrackedArrow(pos.subtract(vel), pos, vel, clientTick));
						}
					} else {
						Vector3d disp = pos.subtract(ex.pos);
						if (disp.lengthSqr() > 1.0E-5) {
							ex.prevPos = ex.pos;
							ex.pos = pos;
							ex.velocity = vel.lengthSqr() > 1.0E-4 ? vel : disp;
							ex.lastActiveTick = clientTick;
							ex.unloadedTick = -1L;
						} else if (vel.lengthSqr() > 1.0E-4) {
							ex.velocity = vel;
							ex.lastActiveTick = clientTick;
							ex.unloadedTick = -1L;
						}
					}
				}
			}
			for (Entity e : level.entitiesForRendering()) {
				if (e instanceof LivingEntity) {
					LivingEntity living = (LivingEntity) e;
					int count = living.getArrowCount();
					Integer prev = OBSERVED_ARROW_COUNTS.put(living.getId(), count);
					if (prev != null && count > prev) {
						matchArrowsToTarget(living, count - prev);
					}
				}
			}
			Iterator<Map.Entry<Integer, TrackedArrow>> it = TRACKED_ARROWS.entrySet().iterator();
			while (it.hasNext()) {
				TrackedArrow a = it.next().getValue();
				if (a.consumed || (clientTick - a.lastActiveTick) > 12L
						|| (a.unloadedTick >= 0L && (clientTick - a.unloadedTick) > 10L)) {
					it.remove();
				}
			}
		} catch (Exception e) {
			BetterArrowsForge116.logOnce("Client fallback tick failed", e);
		}
	}

	private static void onArrowUnload(AbstractArrowEntity arrow) {
		if (hasServerMod()) return;
		TrackedArrow tracked = TRACKED_ARROWS.get(arrow.getId());
		if (tracked != null) {
			tracked.unloadedTick = clientTick;
		} else if (arrow.getDeltaMovement().lengthSqr() > 1.0E-4) {
			Vector3d pos = arrow.position();
			Vector3d vel = arrow.getDeltaMovement();
			TrackedArrow fresh = new TrackedArrow(pos.subtract(vel), pos, vel, clientTick);
			fresh.unloadedTick = clientTick;
			TRACKED_ARROWS.put(arrow.getId(), fresh);
		}
	}

	private static void matchArrowsToTarget(LivingEntity target, int hits) {
		AxisAlignedBB box = target.getBoundingBox();
		AxisAlignedBB inflated = box.inflate(0.35);
		Vector3d targetPos = target.position();
		for (int h = 0; h < hits; h++) {
			TrackedArrow bestArrow = null;
			Vector3d bestHit = null;
			Vector3d bestDir = null;
			double bestScore = Double.POSITIVE_INFINITY;
			for (TrackedArrow c : TRACKED_ARROWS.values()) {
				if (c.consumed) continue;
				Vector3d dir = c.velocity.normalize();
				if (dir.lengthSqr() < 1.0E-8) continue;
				Vector3d s = c.prevPos.subtract(dir.scale(1.5));
				Vector3d e = c.pos.add(dir.scale(3.0));
				Optional<Vector3d> hit = box.clip(s, e);
				int tier = 0;
				if (!hit.isPresent()) {
					hit = inflated.clip(s, e);
					tier = 1;
				}
				if (!hit.isPresent()) continue;
				double score = tier * 10.0 + c.pos.distanceTo(hit.get());
				if (score < bestScore) {
					bestScore = score;
					bestArrow = c;
					bestHit = hit.get();
					bestDir = dir;
				}
			}
			if (bestArrow == null) break;
			bestArrow.consumed = true;
			Vector3d off = bestHit.subtract(bestDir.scale(0.2)).subtract(targetPos);
			Target t = BY_TARGET.computeIfAbsent(target.getId(), id -> new Target());
			t.entries.add(new Entry(CLIENT_PREDICTED_IDS.getAndDecrement(), off, bestDir, target.yBodyRot, true));
			trimOldest(t, BetterArrowsForge116.MAX_STUCK_ARROWS);
		}
	}

	private static void onClientBlockImpact(BlockState state, BlockRayTraceResult hitResult) {
		if (hasServerMod()) return;
		ClientWorld level = Minecraft.getInstance().level;
		if (level == null || state.isAir()) return;
		BetterArrowsConfig.ImpactParticles.Block cfg = BetterArrowsConfig.get().impactParticles.block;
		if (!cfg.enabled || cfg.count <= 0) return;
		Direction dir = hitResult.getDirection();
		Vector3d normal = new Vector3d(dir.getStepX(), dir.getStepY(), dir.getStepZ());
		Vector3d spawn = hitResult.getLocation().add(normal.scale(0.1));
		BlockParticleData opt = new BlockParticleData(ParticleTypes.BLOCK, state);
		Random rnd = level.getRandom();
		for (int i = 0; i < cfg.count; i++) {
			level.addParticle(opt,
					spawn.x + (rnd.nextDouble() - 0.5) * normal.x * 0.2,
					spawn.y + (rnd.nextDouble() - 0.5) * normal.y * 0.2,
					spawn.z + (rnd.nextDouble() - 0.5) * normal.z * 0.2,
					(rnd.nextDouble() - 0.5) * 0.15 + normal.x * 0.08,
					(rnd.nextDouble() - 0.5) * 0.15 + normal.y * 0.08,
					(rnd.nextDouble() - 0.5) * 0.15 + normal.z * 0.08);
		}
	}

	@FunctionalInterface
	private interface RootVisitor {
		boolean visit(ModelRenderer part, String path);
	}

	private static final class Best {
		float score = Float.MAX_VALUE;
		float distSq = Float.MAX_VALUE;
		String partPath;
		int cubeIndex = -1;
		Vector3d offsetBlocks;
		Mat4 poseMatrix;
	}

	public static final class StuckArrowLayer116<T extends LivingEntity, M extends EntityModel<T>> extends LayerRenderer<T, M> {
		private final EntityRendererManager dispatcher;
		private WeakReference<ArrowEntity> dummyArrow = new WeakReference<>(null);

		public StuckArrowLayer116(IEntityRenderer<T, M> renderer, EntityRendererManager dispatcher) {
			super(renderer);
			this.dispatcher = dispatcher;
		}

		@Override
		public void render(MatrixStack poseStack, IRenderTypeBuffer buffers, int light, T entity, float limbSwing,
				float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
			RenderAccess access = (RenderAccess) entity;
			List<Entry> arrows = access.betterArrows$getStuckArrows();
			if (arrows.isEmpty()) return;
			MatrixStack.Entry base = poseStack.last();
			try {
				double x = MathHelper.lerp(partialTick, entity.xOld, entity.getX());
				double y = MathHelper.lerp(partialTick, entity.yOld, entity.getY());
				double z = MathHelper.lerp(partialTick, entity.zOld, entity.getZ());
				float bodyRot = renderedBodyRot(entity, partialTick);
				long pass = access.betterArrows$getRenderPass();
				renderAll(poseStack, arrows, x, y, z, bodyRot, pass, getParentModel(),
						ps -> drawArrow(ps, buffers, light, partialTick, entity.level));
			} catch (Exception e) {
				for (int i = 0; i < MAX_UNWIND && poseStack.last() != base; i++) {
					poseStack.popPose();
				}
				BetterArrowsForge116.logOnce("Failed to render stuck arrows on " + entity.getClass().getName(), e);
			}
		}

		private void drawArrow(MatrixStack ps, IRenderTypeBuffer buffers, int light, float partialTick, World level) {
			ArrowEntity arrow = this.dummyArrow.get();
			if (arrow == null || arrow.level != level) {
				arrow = new ArrowEntity(EntityType.ARROW, level);
				this.dummyArrow = new WeakReference<>(arrow);
			}
			arrow.yRot = 90.0F;
			arrow.yRotO = 90.0F;
			arrow.xRot = 0.0F;
			arrow.xRotO = 0.0F;
			this.dispatcher.getRenderer(arrow).render(arrow, 0.0F, partialTick, ps, buffers, light);
		}
	}

	private static float renderedBodyRot(LivingEntity entity, float partialTick) {
		float bodyRot = MathHelper.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
		if (entity.isPassenger() && entity.getVehicle() instanceof LivingEntity) {
			LivingEntity vehicle = (LivingEntity) entity.getVehicle();
			float headRot = MathHelper.rotLerp(partialTick, entity.yHeadRotO, entity.yHeadRot);
			bodyRot = MathHelper.rotLerp(partialTick, vehicle.yBodyRotO, vehicle.yBodyRot);
			float rel = MathHelper.wrapDegrees(headRot - bodyRot);
			if (rel < -85.0F) rel = -85.0F;
			if (rel >= 85.0F) rel = 85.0F;
			bodyRot = headRot - rel;
			if (rel * rel > 2500.0F) bodyRot += rel * 0.2F;
		}
		return bodyRot;
	}

	private static void renderAll(MatrixStack ps, List<Entry> arrows, double x, double y, double z,
			float bodyRot, long pass, EntityModel<?> model, Consumer<MatrixStack> drawer) {
		boolean canResolve = insideLevelEntitySubmit || !seenLevelEntitySubmit;
		int budget = MAX_RESOLVES_PER_FRAME;
		int remaining = 0;
		for (Entry e : arrows) {
			if (canResolve && budget > 0 && !e.isResolved() && !e.givenUp()) {
				budget--;
				resolve(e, ps, x, y, z, bodyRot, model);
			}
			if (e.isResolved()) remaining++;
		}
		if (remaining == 0) return;
		int[] left = { remaining };
		forEachRoot(model, ps, (part, path) -> {
			left[0] = renderMatching(part, ps, path, arrows, drawer, pass, left[0]);
			return left[0] > 0;
		});
	}

	private static int renderMatching(ModelRenderer part, MatrixStack ps, String path, List<Entry> arrows,
			Consumer<MatrixStack> drawer, long pass, int remaining) {
		ModelRenderer116Accessor acc = (ModelRenderer116Accessor) part;
		List<ModelRenderer.ModelBox> cubes = acc.betterArrows$cubes();
		List<ModelRenderer> children = acc.betterArrows$children();
		if (cubes.isEmpty() && children.isEmpty()) return remaining;

		ps.pushPose();
		part.translateAndRotate(ps);
		for (Entry entry : arrows) {
			if (remaining <= 0) break;
			if (path.equals(entry.resolvedPartPath)) {
				if (entry.lastRenderedPass != pass && entry.boneLocalOffset != null && entry.boneLocalDirection != null) {
					entry.lastRenderedPass = pass;
					ps.pushPose();
					ps.translate(entry.boneLocalOffset.x, entry.boneLocalOffset.y, entry.boneLocalOffset.z);
					float[] s = Mat4.from(ps.last()).getScale();
					ps.scale(safeInv(s[0]), safeInv(s[1]), safeInv(s[2]));
					rotateFromPosX(ps, (float) entry.boneLocalDirection.x, (float) entry.boneLocalDirection.y, (float) entry.boneLocalDirection.z);
					drawer.accept(ps);
					ps.popPose();
				}
				remaining--;
			}
		}
		if (remaining > 0) {
			String cp = path + "/";
			for (int i = 0; i < children.size() && remaining > 0; i++) {
				remaining = renderMatching(children.get(i), ps, cp + "#" + i, arrows, drawer, pass, remaining);
			}
		}
		ps.popPose();
		return remaining;
	}

	private static float safeInv(float s) {
		return Float.isFinite(s) && s != 0.0F ? 1.0F / s : 1.0F;
	}

	private static void resolve(Entry entry, MatrixStack ps, double x, double y, double z, float bodyRot, EntityModel<?> model) {
		entry.resolveAttempts++;
		float yawDeltaRad = MathHelper.wrapDegrees(entry.hitBodyYaw - bodyRot) * ((float) Math.PI / 180.0F);
		Vector3d worldPos = new Vector3d(x, y, z).add(entry.hitOffset.yRot(yawDeltaRad));
		Vector3d dir = entry.hitDirection.yRot(yawDeltaRad);
		Vector3d camRel = worldPos.subtract(entitySubmitCameraPos);
		float tx = (float) camRel.x, ty = (float) camRel.y, tz = (float) camRel.z;
		float tdx = (float) dir.x, tdy = (float) dir.y, tdz = (float) dir.z;
		if (!Float.isFinite(tx) || !Float.isFinite(ty) || !Float.isFinite(tz)) return;
		Mat4 basePose = entitySubmitBasePose;
		if (basePose != null) {
			float[] vp = basePose.transformPoint(tx, ty, tz);
			float[] vd = basePose.transformDir(tdx, tdy, tdz);
			if (vp == null || vd == null) return;
			tx = vp[0]; ty = vp[1]; tz = vp[2];
			tdx = vd[0]; tdy = vd[1]; tdz = vd[2];
		}

		final float ftx = tx, fty = ty, ftz = tz, ftdx = tdx, ftdy = tdy, ftdz = tdz;
		Best best = new Best();
		forEachRoot(model, ps, (part, path) -> {
			searchCubes(part, ps, path, ftx, fty, ftz, ftdx, ftdy, ftdz, best, "", Mat4.from(ps.last()));
			return true;
		});
		if (best.partPath == null || best.distSq > MAX_RESOLVE_DIST_SQ) return;
		Mat4 inv = best.poseMatrix.invert();
		if (inv == null) return;
		float[] ld = inv.transformDir(tdx, tdy, tdz);
		if (ld == null || best.offsetBlocks == null || best.offsetBlocks.length() > MAX_LOCAL_OFFSET_BLOCKS) return;

		entry.resolvedPartPath = best.partPath;
		entry.resolvedCubeIndex = best.cubeIndex;
		entry.boneLocalOffset = best.offsetBlocks;
		entry.boneLocalDirection = new Vector3d(ld[0], ld[1], ld[2]).normalize();
	}

	private static void searchCubes(ModelRenderer part, MatrixStack ps, String path,
			float tx, float ty, float tz, float tdx, float tdy, float tdz,
			Best best, String anchorPath, Mat4 anchorPose) {
		ModelRenderer116Accessor acc = (ModelRenderer116Accessor) part;
		List<ModelRenderer.ModelBox> cubes = acc.betterArrows$cubes();
		List<ModelRenderer> children = acc.betterArrows$children();
		if (cubes.isEmpty() && children.isEmpty()) return;

		ps.pushPose();
		part.translateAndRotate(ps);
		Mat4 cur = Mat4.from(ps.last());
		int slash = path.lastIndexOf('/');
		String seg = slash < 0 ? path : path.substring(slash + 1);
		if (!seg.startsWith("EMF_")) {
			anchorPath = path;
			anchorPose = cur;
		}
		if (!cubes.isEmpty()) {
			Mat4 inv = cur.invert();
			if (inv != null) {
				float[] lb = inv.transformPoint(tx, ty, tz);
				if (lb != null) {
					float lx = lb[0] * PIXELS_PER_BLOCK, ly = lb[1] * PIXELS_PER_BLOCK, lz = lb[2] * PIXELS_PER_BLOCK;
					for (int i = 0; i < cubes.size(); i++) {
						scoreCube(cubes.get(i), path, i, lx, ly, lz, inv, tdx, tdy, tdz, cur, best, anchorPath, anchorPose);
					}
				}
			}
		}
		String cp = path + "/";
		for (int i = 0; i < children.size(); i++) {
			searchCubes(children.get(i), ps, cp + "#" + i, tx, ty, tz, tdx, tdy, tdz, best, anchorPath, anchorPose);
		}
		ps.popPose();
	}

	private static void scoreCube(ModelRenderer.ModelBox cube, String path, int idx, float lx, float ly, float lz,
			Mat4 inv, float tdx, float tdy, float tdz, Mat4 cur, Best best, String anchorPath, Mat4 anchorPose) {
		if (!(cube.minX <= cube.maxX && cube.minY <= cube.maxY && cube.minZ <= cube.maxZ)) return;
		float cx = clamp(lx, cube.minX, cube.maxX);
		float cy = clamp(ly, cube.minY, cube.maxY);
		float cz = clamp(lz, cube.minZ, cube.maxZ);
		float dx = lx - cx, dy = ly - cy, dz = lz - cz;
		float distSq = dx * dx + dy * dy + dz * dz;
		if (!Float.isFinite(distSq) || distSq > MAX_RESOLVE_DIST_SQ) return;
		int depth = 0;
		for (int i = 0; i < path.length(); i++) if (path.charAt(i) == '/') depth++;
		float score = distSq + DEPTH_PENALTY * depth;
		if (score >= best.score) return;

		float fx = cx, fy = cy, fz = cz;
		float[] dl = inv.transformDir(tdx, tdy, tdz);
		if (dl != null) {
			float[] onPath = distSq == 0.0F
					? rayBox(lx, ly, lz, -dl[0], -dl[1], -dl[2], cube, true)
					: rayBox(lx, ly, lz, dl[0], dl[1], dl[2], cube, false);
			if (onPath != null) { fx = onPath[0]; fy = onPath[1]; fz = onPath[2]; }
		}
		float[] wp = cur.transformPoint(fx / PIXELS_PER_BLOCK, fy / PIXELS_PER_BLOCK, fz / PIXELS_PER_BLOCK);
		Mat4 aInv = anchorPose.invert();
		if (wp == null || aInv == null) return;
		float[] al = aInv.transformPoint(wp[0], wp[1], wp[2]);
		if (al == null) return;
		best.score = score;
		best.distSq = distSq;
		best.partPath = anchorPath;
		best.cubeIndex = idx;
		best.offsetBlocks = new Vector3d(al[0], al[1], al[2]);
		best.poseMatrix = anchorPose.copy();
	}

	private static float[] rayBox(float px, float py, float pz, float dx, float dy, float dz,
			ModelRenderer.ModelBox c, boolean useExit) {
		float tMin = Float.NEGATIVE_INFINITY, tMax = Float.POSITIVE_INFINITY;
		if (Math.abs(dx) > 1.0E-6F) {
			float t1 = (c.minX - px) / dx, t2 = (c.maxX - px) / dx;
			tMin = Math.max(tMin, Math.min(t1, t2)); tMax = Math.min(tMax, Math.max(t1, t2));
		} else if (px < c.minX || px > c.maxX) return null;
		if (Math.abs(dy) > 1.0E-6F) {
			float t1 = (c.minY - py) / dy, t2 = (c.maxY - py) / dy;
			tMin = Math.max(tMin, Math.min(t1, t2)); tMax = Math.min(tMax, Math.max(t1, t2));
		} else if (py < c.minY || py > c.maxY) return null;
		if (Math.abs(dz) > 1.0E-6F) {
			float t1 = (c.minZ - pz) / dz, t2 = (c.maxZ - pz) / dz;
			tMin = Math.max(tMin, Math.min(t1, t2)); tMax = Math.min(tMax, Math.max(t1, t2));
		} else if (pz < c.minZ || pz > c.maxZ) return null;
		float t = useExit ? tMax : tMin;
		if (tMax < 0.0F || tMin > tMax || !Float.isFinite(t)) return null;
		t = Math.max(t, 0.0F);
		return new float[] { px + dx * t, py + dy * t, pz + dz * t };
	}

	private static float clamp(float v, float min, float max) {
		return v < min ? min : (v > max ? max : v);
	}

	private static void forEachRoot(EntityModel<?> model, MatrixStack ps, RootVisitor visitor) {
		if (model instanceof AgeableModel<?>) {
			AgeableModel<?> list = (AgeableModel<?>) model;
			AgeableModel116Accessor acc = (AgeableModel116Accessor) list;
			boolean eggShift = list instanceof TurtleModel<?> && ((TurtleModel116Accessor) list).betterArrows$eggBelly().visible;
			if (eggShift) { ps.pushPose(); ps.translate(0.0, -0.08, 0.0); }
			int[] idx = { 0 };
			if (list.young) {
				ps.pushPose();
				if (acc.betterArrows$scaleHead()) {
					float hs = 1.5F / acc.betterArrows$babyHeadScale();
					ps.scale(hs, hs, hs);
				}
				ps.translate(0.0, acc.betterArrows$yHeadOffset() / 16.0F, acc.betterArrows$zHeadOffset() / 16.0F);
			}
			boolean more = visitParts(list, acc.betterArrows$headParts(), idx, visitor);
			if (list.young) ps.popPose();
			if (more) {
				if (list.young) {
					ps.pushPose();
					float bs = 1.0F / acc.betterArrows$babyBodyScale();
					ps.scale(bs, bs, bs);
					ps.translate(0.0, acc.betterArrows$bodyYOffset() / 16.0F, 0.0);
				}
				visitParts(list, acc.betterArrows$bodyParts(), idx, visitor);
				if (list.young) ps.popPose();
			}
			if (eggShift) ps.popPose();
		} else if (model instanceof SegmentedModel<?>) {
			int i = 0;
			for (ModelRenderer p : ((SegmentedModel<?>) model).parts()) {
				if (!visitor.visit(p, "/#" + i++)) return;
			}
		} else if (model instanceof LlamaModel<?>) {
			LlamaModel<?> llama = (LlamaModel<?>) model;
			LlamaModel116Accessor p = (LlamaModel116Accessor) llama;
			if (!llama.young) {
				if (visitor.visit(p.betterArrows$head(), "/head") && visitor.visit(p.betterArrows$body(), "/body")) {
					visitLlamaLegs(p, visitor);
				}
			} else {
				ps.pushPose(); ps.scale(0.71428573F, 0.64935064F, 0.7936508F); ps.translate(0.0, 1.3125, 0.22);
				boolean more = visitor.visit(p.betterArrows$head(), "/head");
				ps.popPose();
				if (!more) return;
				ps.pushPose(); ps.scale(0.625F, 0.45454544F, 0.45454544F); ps.translate(0.0, 2.0625, 0.0);
				more = visitor.visit(p.betterArrows$body(), "/body");
				ps.popPose();
				if (!more) return;
				ps.pushPose(); ps.scale(0.45454544F, 0.41322312F, 0.45454544F); ps.translate(0.0, 2.0625, 0.0);
				visitLlamaLegs(p, visitor);
				ps.popPose();
			}
		} else if (model instanceof RabbitModel<?>) {
			RabbitModel<?> r = (RabbitModel<?>) model;
			RabbitModel116Accessor p = (RabbitModel116Accessor) r;
			if (!r.young) {
				ps.pushPose(); ps.scale(0.6F, 0.6F, 0.6F); ps.translate(0.0, 1.0, 0.0);
				if (visitRabbitBody(p, visitor) && visitor.visit(p.betterArrows$head(), "/head")
						&& visitor.visit(p.betterArrows$earRight(), "/right_ear")
						&& visitor.visit(p.betterArrows$earLeft(), "/left_ear")
						&& visitor.visit(p.betterArrows$tail(), "/tail")) {
					visitor.visit(p.betterArrows$nose(), "/nose");
				}
				ps.popPose();
			} else {
				ps.pushPose(); ps.scale(0.56666666F, 0.56666666F, 0.56666666F); ps.translate(0.0, 1.375, 0.125);
				boolean more = visitor.visit(p.betterArrows$head(), "/head")
						&& visitor.visit(p.betterArrows$earLeft(), "/left_ear")
						&& visitor.visit(p.betterArrows$earRight(), "/right_ear")
						&& visitor.visit(p.betterArrows$nose(), "/nose");
				ps.popPose();
				if (more) {
					ps.pushPose(); ps.scale(0.4F, 0.4F, 0.4F); ps.translate(0.0, 2.25, 0.0);
					if (visitRabbitBody(p, visitor)) visitor.visit(p.betterArrows$tail(), "/tail");
					ps.popPose();
				}
			}
		}
	}

	private static boolean visitParts(AgeableModel<?> list, Iterable<ModelRenderer> parts, int[] idx, RootVisitor v) {
		for (ModelRenderer part : parts) {
			String path = list instanceof BipedModel<?> ? bipedPath((BipedModel<?>) list, part) : null;
			if (path == null) path = "/#" + idx[0];
			idx[0]++;
			if (!v.visit(part, path)) return false;
		}
		return true;
	}

	private static String bipedPath(BipedModel<?> m, ModelRenderer p) {
		if (p == m.head) return "/head";
		if (p == m.hat) return "/head/hat";
		if (p == m.body) return "/body";
		if (p == m.rightArm) return "/right_arm";
		if (p == m.leftArm) return "/left_arm";
		if (p == m.rightLeg) return "/right_leg";
		if (p == m.leftLeg) return "/left_leg";
		if (m instanceof PlayerModel<?>) {
			PlayerModel<?> pl = (PlayerModel<?>) m;
			if (p == pl.jacket) return "/body/jacket";
			if (p == pl.rightSleeve) return "/right_arm/right_sleeve";
			if (p == pl.leftSleeve) return "/left_arm/left_sleeve";
			if (p == pl.rightPants) return "/right_leg/right_pants";
			if (p == pl.leftPants) return "/left_leg/left_pants";
		}
		return null;
	}

	private static void visitLlamaLegs(LlamaModel116Accessor p, RootVisitor v) {
		if (v.visit(p.betterArrows$leg0(), "/right_hind_leg")
				&& v.visit(p.betterArrows$leg1(), "/left_hind_leg")
				&& v.visit(p.betterArrows$leg2(), "/right_front_leg")
				&& v.visit(p.betterArrows$leg3(), "/left_front_leg")
				&& v.visit(p.betterArrows$chest1(), "/right_chest")) {
			v.visit(p.betterArrows$chest2(), "/left_chest");
		}
	}

	private static boolean visitRabbitBody(RabbitModel116Accessor p, RootVisitor v) {
		return v.visit(p.betterArrows$rearFootLeft(), "/left_hind_foot")
				&& v.visit(p.betterArrows$rearFootRight(), "/right_hind_foot")
				&& v.visit(p.betterArrows$haunchLeft(), "/left_haunch")
				&& v.visit(p.betterArrows$haunchRight(), "/right_haunch")
				&& v.visit(p.betterArrows$body(), "/body")
				&& v.visit(p.betterArrows$frontLegLeft(), "/left_front_leg")
				&& v.visit(p.betterArrows$frontLegRight(), "/right_front_leg");
	}

	private static void rotateFromPosX(MatrixStack ps, float dx, float dy, float dz) {
		float lenSq = dx * dx + dy * dy + dz * dz;
		float nx = 1.0F, ny = 0.0F, nz = 0.0F;
		if (Float.isFinite(lenSq) && lenSq > 1.0E-12F) {
			float inv = (float) (1.0 / Math.sqrt(lenSq));
			nx = dx * inv; ny = dy * inv; nz = dz * inv;
		}
		if (nx > -0.999999F) {
			float s = (float) Math.sqrt(2.0 * (1.0 + nx));
			float invS = 1.0F / s;
			ps.mulPose(new Quaternion(0.0F, -nz * invS, ny * invS, 0.5F * s));
		} else {
			ps.mulPose(new Quaternion(0.0F, 1.0F, 0.0F, 0.0F));
		}
	}

	private static final class Mat4 {
		private final float[] m;

		private Mat4(float[] m) {
			this.m = m;
		}

		static Mat4 from(MatrixStack.Entry pose) {
			float[] arr = new float[16];
			pose.pose().store(FloatBuffer.wrap(arr));
			return new Mat4(arr);
		}

		Mat4 copy() {
			float[] arr = new float[16];
			System.arraycopy(this.m, 0, arr, 0, 16);
			return new Mat4(arr);
		}

		Mat4 invert() {
			float[] a = this.m;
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
			return new Mat4(inv);
		}

		boolean isPureRotation() {
			float[] a = this.m;
			if (!near(a[12], 0) || !near(a[13], 0) || !near(a[14], 0) || !near(a[15], 1)
					|| !near(a[3], 0) || !near(a[7], 0) || !near(a[11], 0)) {
				return false;
			}
			float c0 = a[0]*a[0] + a[1]*a[1] + a[2]*a[2];
			float c1 = a[4]*a[4] + a[5]*a[5] + a[6]*a[6];
			float c2 = a[8]*a[8] + a[9]*a[9] + a[10]*a[10];
			float d01 = a[0]*a[4] + a[1]*a[5] + a[2]*a[6];
			float d02 = a[0]*a[8] + a[1]*a[9] + a[2]*a[10];
			float d12 = a[4]*a[8] + a[5]*a[9] + a[6]*a[10];
			return Math.abs(c0 - 1.0F) < 1.0E-3F && Math.abs(c1 - 1.0F) < 1.0E-3F && Math.abs(c2 - 1.0F) < 1.0E-3F
					&& Math.abs(d01) < 1.0E-3F && Math.abs(d02) < 1.0E-3F && Math.abs(d12) < 1.0E-3F;
		}

		private static boolean near(float v, float e) { return Math.abs(v - e) <= 1.0E-5F; }

		float[] transformPoint(float x, float y, float z) {
			float[] a = this.m;
			float rx = a[0]*x + a[4]*y + a[8]*z + a[12];
			float ry = a[1]*x + a[5]*y + a[9]*z + a[13];
			float rz = a[2]*x + a[6]*y + a[10]*z + a[14];
			return (Float.isFinite(rx) && Float.isFinite(ry) && Float.isFinite(rz)) ? new float[]{rx, ry, rz} : null;
		}

		float[] transformDir(float x, float y, float z) {
			float[] a = this.m;
			float rx = a[0]*x + a[4]*y + a[8]*z;
			float ry = a[1]*x + a[5]*y + a[9]*z;
			float rz = a[2]*x + a[6]*y + a[10]*z;
			return (Float.isFinite(rx) && Float.isFinite(ry) && Float.isFinite(rz)) ? new float[]{rx, ry, rz} : null;
		}

		float[] getScale() {
			float[] a = this.m;
			return new float[] {
					(float) Math.sqrt(a[0]*a[0] + a[1]*a[1] + a[2]*a[2]),
					(float) Math.sqrt(a[4]*a[4] + a[5]*a[5] + a[6]*a[6]),
					(float) Math.sqrt(a[8]*a[8] + a[9]*a[9] + a[10]*a[10])
			};
		}
	}

	public static final class NativeConfigScreen116 extends Screen {
		private final Screen parent;
		private final int page;

		public NativeConfigScreen116(Screen parent, int page) {
			super(new TranslationTextComponent("betterarrows.config.title"));
			this.parent = parent;
			this.page = page;
		}

		@Override
		protected void init() {
			BetterArrowsConfig cfg = BetterArrowsConfig.get();
			int cx = this.width / 2;
			int tabW = 96;
			addTab(cx - tabW - 4 - tabW / 2, 28, tabW, "category.arrows", 0);
			addTab(cx - tabW / 2, 28, tabW, "category.impact", 1);
			addTab(cx + tabW / 2 + 4, 28, tabW, "category.ricochet", 2);

			int y = 56, step = 23;
			if (page == 0) {
				int w = 240, x = cx - w / 2;
				addButton(new Button(x, y, w, 20, boolLbl("stuckArrows", cfg.stuckArrows.enabled), b -> {
					cfg.stuckArrows.enabled = !cfg.stuckArrows.enabled;
					b.setMessage(boolLbl("stuckArrows", cfg.stuckArrows.enabled));
				}));
				addButton(new Button(x, y + step, w, 20, boolLbl("stickThroughInvulnerability", cfg.stickThroughInvulnerability.enabled), b -> {
					cfg.stickThroughInvulnerability.enabled = !cfg.stickThroughInvulnerability.enabled;
					b.setMessage(boolLbl("stickThroughInvulnerability", cfg.stickThroughInvulnerability.enabled));
				}));
				addButton(new Button(x, y + step * 2, w, 20, boolLbl("debugLogging", cfg.debugLogging), b -> {
					cfg.debugLogging = !cfg.debugLogging;
					b.setMessage(boolLbl("debugLogging", cfg.debugLogging));
				}));
			} else if (page == 1) {
				int w = 240, x = cx - w / 2;
				addButton(new Button(x, y, w, 20, boolLbl("surfaceSounds", cfg.surfaceSounds.enabled), b -> {
					cfg.surfaceSounds.enabled = !cfg.surfaceSounds.enabled;
					b.setMessage(boolLbl("surfaceSounds", cfg.surfaceSounds.enabled));
				}));
				addButton(new IntSlider(x, y + step, w, 20, "surfaceSoundsVolume", 0, 100, Math.round(cfg.surfaceSounds.volume * 100.0F), v -> cfg.surfaceSounds.volume = v / 100.0F));
				addButton(new Button(x, y + step * 2, w, 20, boolLbl("blockParticles", cfg.impactParticles.block.enabled), b -> {
					cfg.impactParticles.block.enabled = !cfg.impactParticles.block.enabled;
					b.setMessage(boolLbl("blockParticles", cfg.impactParticles.block.enabled));
				}));
				addButton(new IntSlider(x, y + step * 3, w, 20, "blockParticlesCount", 0, 32, cfg.impactParticles.block.count, v -> cfg.impactParticles.block.count = v));
			} else {
				int colW = 154, lx = cx - colW - 4, rx = cx + 4;
				addButton(new Button(lx, y, colW, 20, boolLbl("ricochet", cfg.ricochet.enabled), b -> {
					cfg.ricochet.enabled = !cfg.ricochet.enabled;
					b.setMessage(boolLbl("ricochet", cfg.ricochet.enabled));
				}));
				addButton(new IntSlider(lx, y + step, colW, 20, "ricochetAngle", 0, 89, Math.round(cfg.ricochet.maxGlancingAngleDegrees), v -> cfg.ricochet.maxGlancingAngleDegrees = v));
				addButton(new IntSlider(lx, y + step * 2, colW, 20, "ricochetEnergy", 5, 100, Math.round(cfg.ricochet.energyRetained * 100.0F), v -> cfg.ricochet.energyRetained = v / 100.0F));
				addButton(new IntSlider(lx, y + step * 3, colW, 20, "ricochetMaxBounces", 0, 8, cfg.ricochet.maxBounces, v -> cfg.ricochet.maxBounces = v));
				addButton(new Button(rx, y, colW, 20, boolLbl("iceSlide", cfg.iceSlide.enabled), b -> {
					cfg.iceSlide.enabled = !cfg.iceSlide.enabled;
					b.setMessage(boolLbl("iceSlide", cfg.iceSlide.enabled));
				}));
				addButton(new IntSlider(rx, y + step, colW, 20, "iceSlideAngle", 0, 89, Math.round(cfg.iceSlide.maxAngleDegrees), v -> cfg.iceSlide.maxAngleDegrees = v));
				addButton(new IntSlider(rx, y + step * 2, colW, 20, "iceSlideKept", 10, 99, Math.round(cfg.iceSlide.speedKept * 100.0F), v -> cfg.iceSlide.speedKept = v / 100.0F));
				addButton(new IntSlider(rx, y + step * 3, colW, 20, "iceSlideSettle", 0, 90, Math.round(cfg.iceSlide.normalKept * 100.0F), v -> cfg.iceSlide.normalKept = v / 100.0F));
				addButton(new IntSlider(rx, y + step * 4, colW, 20, "iceSlideMax", 1, 200, cfg.iceSlide.maxSlides, v -> cfg.iceSlide.maxSlides = v));
				addButton(new IntSlider(rx, y + step * 5, colW, 20, "iceBounce", 5, 90, Math.round(cfg.iceSlide.hardBounceKept * 100.0F), v -> cfg.iceSlide.hardBounceKept = v / 100.0F));
			}

			int fy = Math.max(204, this.height - 28);
			addButton(new Button(cx - 110, fy, 105, 20, new StringTextComponent("Reset"), b -> {
				BetterArrowsConfig.resetDefaults();
				this.minecraft.setScreen(new NativeConfigScreen116(this.parent, this.page));
			}));
			addButton(new Button(cx + 5, fy, 105, 20, DialogTexts.GUI_DONE, b -> onClose()));
		}

		private void addTab(int x, int y, int w, String key, int p) {
			String lbl = new TranslationTextComponent("betterarrows.config." + key).getString();
			Button b = new Button(x, y, w, 20, new StringTextComponent(p == page ? "[" + lbl + "]" : lbl),
					btn -> this.minecraft.setScreen(new NativeConfigScreen116(this.parent, p)));
			b.active = p != page;
			addButton(b);
		}

		private static ITextComponent boolLbl(String key, boolean val) {
			return new StringTextComponent(new TranslationTextComponent("betterarrows.config." + key).getString()
					+ ": " + (val ? DialogTexts.OPTION_ON : DialogTexts.OPTION_OFF).getString());
		}

		@Override
		public void onClose() {
			BetterArrowsConfig.save();
			if (this.minecraft != null) this.minecraft.setScreen(this.parent);
		}

		@Override
		public void render(MatrixStack ms, int mx, int my, float pt) {
			this.renderBackground(ms);
			drawCenteredString(ms, this.font, this.title, this.width / 2, 12, 0xFFFFFF);
			super.render(ms, mx, my, pt);
		}

		private static final class IntSlider extends AbstractSlider {
			private final String key;
			private final int min, max;
			private final IntConsumer setter;

			IntSlider(int x, int y, int w, int h, String key, int min, int max, int init, IntConsumer setter) {
				super(x, y, w, h, new StringTextComponent(""), (double) (Math.max(min, Math.min(max, init)) - min) / (double) Math.max(1, max - min));
				this.key = key; this.min = min; this.max = max; this.setter = setter;
				updateMessage();
			}

			private int cur() { return (int) Math.round(min + this.value * (max - min)); }

			@Override
			protected void updateMessage() {
				setMessage(new StringTextComponent(new TranslationTextComponent("betterarrows.config." + key).getString() + ": " + cur()));
			}

			@Override
			protected void applyValue() { setter.accept(cur()); }
		}
	}
}
