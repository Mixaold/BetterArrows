package net.betterarrows.client;

import net.betterarrows.ArrowStuckPacket112;
import net.betterarrows.BetterArrows112Config;
import net.betterarrows.BetterArrows112Mod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderLivingBase;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.layers.LayerArrow;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import java.lang.reflect.Field;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@SideOnly(Side.CLIENT)
public final class BetterArrows112Client {
	private static final int MAX_RESOLVE_ATTEMPTS = 120;
	private static final long TRIM_GRACE_NANOS = 2_000_000_000L;

	public static final class Entry {
		public final long hitId;
		public final Vec3d hitOffset;
		public final Vec3d hitDirection;
		public final float hitBodyYaw;
		public String resolvedPartPath;
		public Vec3d boneLocalOffset;
		public Vec3d boneLocalDirection;
		public int resolveAttempts;
		public long lastRenderedPass = Long.MIN_VALUE;
		private final long arrivalNanos = System.nanoTime();

		Entry(long hitId, Vec3d hitOffset, Vec3d hitDirection, float hitBodyYaw) {
			this.hitId = hitId;
			this.hitOffset = hitOffset;
			this.hitDirection = hitDirection;
			this.hitBodyYaw = hitBodyYaw;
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

	private static final Map<Integer, Target> BY_TARGET = new HashMap<>();
	private static final FloatBuffer GL_BUF = BufferUtils.createFloatBuffer(16);

	static boolean currentRenderIsWorld;
	static double currentRenderX, currentRenderY, currentRenderZ;
	static float[] currentViewMatrix;
	static long currentRenderPass;
	private static long passCounter;

	private BetterArrows112Client() {
	}

	public static void init() {
		MinecraftForge.EVENT_BUS.register(new BetterArrows112Client());
	}

	@SuppressWarnings("unchecked")
	public static void postInit() {
		RenderManager rm = Minecraft.getMinecraft().getRenderManager();
		Set<RenderLivingBase<?>> seen = new HashSet<>();
		for (Render<? extends Entity> r : rm.entityRenderMap.values()) {
			if (r instanceof RenderLivingBase<?>) seen.add((RenderLivingBase<?>) r);
		}
		for (RenderPlayer rp : rm.getSkinMap().values()) {
			if (rp != null) seen.add(rp);
		}

		Field layersField = null;
		try {
			layersField = ReflectionHelper.findField(RenderLivingBase.class, "layerRenderers", "field_177097_h");
		} catch (Exception e) {
			BetterArrows112Mod.LOGGER.warn("Could not reflect RenderLivingBase.layerRenderers", e);
		}

		for (RenderLivingBase<?> r : seen) {
			attachToRenderer((RenderLivingBase<EntityLivingBase>) r, layersField);
		}
	}

	@SuppressWarnings("unchecked")
	private static void attachToRenderer(RenderLivingBase<EntityLivingBase> renderer, Field layersField) {
		if (layersField != null) {
			try {
				List<LayerRenderer<EntityLivingBase>> layers = (List<LayerRenderer<EntityLivingBase>>) layersField.get(renderer);
				for (int i = 0; i < layers.size(); i++) {
					LayerRenderer<EntityLivingBase> existing = layers.get(i);
					if (existing instanceof LayerArrow) {
						layers.set(i, new FilteredLayerArrow(existing));
					}
				}
			} catch (Exception e) {
				BetterArrows112Mod.LOGGER.warn("Failed wrapping LayerArrow on " + renderer.getClass().getName(), e);
			}
		}
		renderer.addLayer(new LayerStuckArrow112(renderer));
	}

	private static final class FilteredLayerArrow implements LayerRenderer<EntityLivingBase> {
		private final LayerRenderer<EntityLivingBase> delegate;

		FilteredLayerArrow(LayerRenderer<EntityLivingBase> delegate) {
			this.delegate = delegate;
		}

		@Override
		public void doRenderLayer(EntityLivingBase entity, float limbSwing, float limbSwingAmount, float partialTicks,
				float ageInTicks, float netHeadYaw, float headPitch, float scale) {
			if (BetterArrows112Config.stuckArrowsEnabled && hasResolvedArrows(entity.getEntityId())) {
				return;
			}
			delegate.doRenderLayer(entity, limbSwing, limbSwingAmount, partialTicks, ageInTicks, netHeadYaw, headPitch, scale);
		}

		@Override
		public boolean shouldCombineTextures() {
			return delegate.shouldCombineTextures();
		}
	}

	@SubscribeEvent
	public void onRenderLivingPre(RenderLivingEvent.Pre<?> event) {
		currentRenderPass = ++passCounter;
		currentRenderX = event.getX();
		currentRenderY = event.getY();
		currentRenderZ = event.getZ();

		GL_BUF.clear();
		GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, GL_BUF);
		float[] m = new float[16];
		GL_BUF.get(m);
		// World rendering passes an orthonormal camera rotation matrix (column lengths == 1.0);
		// GUI entity preview applies a ~30x scale so column-0 length is far from 1.0 (G17 guard).
		float c0Sq = m[0] * m[0] + m[1] * m[1] + m[2] * m[2];
		float c1Sq = m[4] * m[4] + m[5] * m[5] + m[6] * m[6];
		currentRenderIsWorld = Math.abs(c0Sq - 1.0F) < 0.02F && Math.abs(c1Sq - 1.0F) < 0.02F;
		currentViewMatrix = m;
	}

	@SubscribeEvent
	public void onClientDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
		BY_TARGET.clear();
	}

	public static void onArrowStuck(ArrowStuckPacket112 pkt) {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc.world == null) return;
		if (!Double.isFinite(pkt.ox) || !Double.isFinite(pkt.oy) || !Double.isFinite(pkt.oz)
				|| !Double.isFinite(pkt.dx) || !Double.isFinite(pkt.dy) || !Double.isFinite(pkt.dz)
				|| !Float.isFinite(pkt.bodyYaw)) {
			return;
		}
		Entity e = mc.world.getEntityByID(pkt.targetEntityId);
		if (!(e instanceof EntityLivingBase)) return;
		Target t = BY_TARGET.computeIfAbsent(pkt.targetEntityId, id -> new Target());
		for (Entry ex : t.entries) {
			if (ex.hitId == pkt.hitId) return;
		}
		t.entries.add(new Entry(pkt.hitId, new Vec3d(pkt.ox, pkt.oy, pkt.oz),
				new Vec3d(pkt.dx, pkt.dy, pkt.dz), pkt.bodyYaw));
		int excess = t.entries.size() - BetterArrows112Mod.MAX_STUCK_ARROWS;
		for (int i = 0; i < excess; i++) t.entries.remove(0);
	}

	public static List<Entry> getForRender(int entityId, int arrowCount) {
		if (!BetterArrows112Config.stuckArrowsEnabled) return Collections.emptyList();
		Target t = BY_TARGET.get(entityId);
		if (t == null) return Collections.emptyList();
		if (t.highWaterArrowCount >= 0 && arrowCount < t.highWaterArrowCount) {
			int excess = t.entries.size() - Math.max(arrowCount, 0);
			long now = System.nanoTime();
			int i = 0;
			while (excess > 0 && i < t.entries.size()) {
				if (now - t.entries.get(i).arrivalNanos >= TRIM_GRACE_NANOS) {
					t.entries.remove(i);
					excess--;
				} else {
					i++;
				}
			}
		}
		t.highWaterArrowCount = Math.max(t.highWaterArrowCount, arrowCount);
		if (t.entries.isEmpty()) {
			BY_TARGET.remove(entityId);
			return Collections.emptyList();
		}
		return t.entries;
	}

	private static boolean hasResolvedArrows(int entityId) {
		Target t = BY_TARGET.get(entityId);
		if (t == null) return false;
		for (Entry e : t.entries) {
			if (e.isResolved()) return true;
		}
		return false;
	}
}
