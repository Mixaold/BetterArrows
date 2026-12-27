package net.betterarrows.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.betterarrows.BetterArrowsMod;
import net.betterarrows.client.StuckArrowClientCache;
import net.betterarrows.client.state.StuckArrowsAccess;
//? if <1.21.3 {
/*import net.betterarrows.compat.Compat;
*///? }
import net.minecraft.client.model.EntityModel;
//? if >=1.18.2 {
import net.minecraft.client.renderer.entity.EntityRendererProvider;
//? }
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;

import java.util.List;
//? if >=1.21.11 {
import net.minecraft.client.model.object.projectile.ArrowModel;
//? } else if >=1.21.3 {
/*import net.minecraft.client.model.ArrowModel;
*///? }
//? if >=26.1 {
import net.minecraft.resources.Identifier;
//? }
//? if >=1.21.10 {
import net.minecraft.client.renderer.SubmitNodeCollector;
//? } else {
/*import net.minecraft.client.renderer.MultiBufferSource;
*///? }
//? if >=1.21.3 {
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.TippableArrowRenderer;
import net.minecraft.client.renderer.entity.state.ArrowRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
//? } else {
/*import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.Level;

import java.lang.ref.WeakReference;
*///? }

/**
 * Per-Minecraft-version render layer adapter around {@link StuckArrowCore}.
 */
//? if >=26.3 {
/*public class StuckArrowRenderLayer<S extends LivingEntityRenderState, M extends EntityModel<S>> extends RenderLayer<S, M> {
	private static final Identifier ARROW_TEXTURE = TippableArrowRenderer.NORMAL_ARROW_LOCATION;

	private final ArrowModel arrowModel;
	private final ArrowRenderState arrowRenderState = new ArrowRenderState();

	public StuckArrowRenderLayer(RenderLayerParent<S, M> renderer, EntityRendererProvider.Context context) {
		super(renderer);
		this.arrowModel = new ArrowModel(context.bakeLayer(ModelLayers.ARROW));
	}

	@Override
	public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, S state, float yRot, float xRot) {
		List<StuckArrowClientCache.Entry> arrows = ((StuckArrowsAccess) state).betterArrows$getStuckArrows();
		if (arrows.isEmpty()) {
			return;
		}

		PoseStack.Pose base = poseStack.last();
		try {
			StuckArrowCore.render(poseStack, arrows, state.x, state.y, state.z, state.bodyRot, state.yRot,
					((StuckArrowsAccess) state).betterArrows$getRenderPass(),
					StuckArrowCore.singleRoot(getParentModel().root()),
					pose -> collector.submitModel(
							arrowModel,
							arrowRenderState,
							pose,
							ARROW_TEXTURE,
							light,
							OverlayTexture.NO_OVERLAY,
							state.outlineColor));
		} catch (Exception e) {
			StuckArrowCore.unwind(poseStack, base);
			BetterArrowsMod.logOnce("Failed to render stuck arrows on " + state.getClass().getName(), e);
		}
	}
}
*///? } else if >=26.1 {
public class StuckArrowRenderLayer<S extends LivingEntityRenderState, M extends EntityModel<S>> extends RenderLayer<S, M> {
	private static final Identifier ARROW_TEXTURE = TippableArrowRenderer.NORMAL_ARROW_LOCATION;

	private final ArrowModel arrowModel;
	private final ArrowRenderState arrowRenderState = new ArrowRenderState();

	public StuckArrowRenderLayer(RenderLayerParent<S, M> renderer, EntityRendererProvider.Context context) {
		super(renderer);
		this.arrowModel = new ArrowModel(context.bakeLayer(ModelLayers.ARROW));
	}

	@Override
	public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, S state, float yRot, float xRot) {
		List<StuckArrowClientCache.Entry> arrows = ((StuckArrowsAccess) state).betterArrows$getStuckArrows();
		if (arrows.isEmpty()) {
			return;
		}

		PoseStack.Pose base = poseStack.last();
		try {
			StuckArrowCore.render(poseStack, arrows, state.x, state.y, state.z, state.bodyRot, state.yRot,
					((StuckArrowsAccess) state).betterArrows$getRenderPass(),
					StuckArrowCore.singleRoot(getParentModel().root()),
					pose -> collector.submitModel(
							arrowModel,
							arrowRenderState,
							pose,
							ARROW_TEXTURE,
							light,
							OverlayTexture.NO_OVERLAY,
							state.outlineColor,
							null));
		} catch (Exception e) {
			StuckArrowCore.unwind(poseStack, base);
			BetterArrowsMod.logOnce("Failed to render stuck arrows on " + state.getClass().getName(), e);
		}
	}
}
//? } else if >=1.21.10 {
/*public class StuckArrowRenderLayer<S extends LivingEntityRenderState, M extends EntityModel<S>> extends RenderLayer<S, M> {
	private final ArrowModel arrowModel;
	private final ArrowRenderState arrowRenderState = new ArrowRenderState();

	public StuckArrowRenderLayer(RenderLayerParent<S, M> renderer, EntityRendererProvider.Context context) {
		super(renderer);
		this.arrowModel = new ArrowModel(context.bakeLayer(ModelLayers.ARROW));
	}

	@Override
	public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, S state, float yRot, float xRot) {
		List<StuckArrowClientCache.Entry> arrows = ((StuckArrowsAccess) state).betterArrows$getStuckArrows();
		if (arrows.isEmpty()) {
			return;
		}

		PoseStack.Pose base = poseStack.last();
		try {
			StuckArrowCore.render(poseStack, arrows, state.x, state.y, state.z, state.bodyRot, state.yRot,
					((StuckArrowsAccess) state).betterArrows$getRenderPass(),
					StuckArrowCore.singleRoot(getParentModel().root()),
					pose -> collector.submitModel(
							arrowModel,
							arrowRenderState,
							pose,
							arrowModel.renderType(TippableArrowRenderer.NORMAL_ARROW_LOCATION),
							light,
							OverlayTexture.NO_OVERLAY,
							state.outlineColor,
							null));
		} catch (Exception e) {
			StuckArrowCore.unwind(poseStack, base);
			BetterArrowsMod.logOnce("Failed to render stuck arrows on " + state.getClass().getName(), e);
		}
	}
}
*///? } else if >=1.21.3 {
/*public class StuckArrowRenderLayer<S extends LivingEntityRenderState, M extends EntityModel<S>> extends RenderLayer<S, M> {
	private final ArrowModel arrowModel;
	private final ArrowRenderState arrowRenderState = new ArrowRenderState();

	public StuckArrowRenderLayer(RenderLayerParent<S, M> renderer, EntityRendererProvider.Context context) {
		super(renderer);
		this.arrowModel = new ArrowModel(context.bakeLayer(ModelLayers.ARROW));
	}

	@Override
	public void render(PoseStack poseStack, MultiBufferSource buffers, int light, S state, float yRot, float xRot) {
		List<StuckArrowClientCache.Entry> arrows = ((StuckArrowsAccess) state).betterArrows$getStuckArrows();
		if (arrows.isEmpty()) {
			return;
		}

		PoseStack.Pose base = poseStack.last();
		try {
			StuckArrowCore.render(poseStack, arrows, state.x, state.y, state.z, state.bodyRot, state.yRot,
					((StuckArrowsAccess) state).betterArrows$getRenderPass(),
					StuckArrowCore.singleRoot(getParentModel().root()),
					pose -> {
						arrowModel.setupAnim(arrowRenderState);
						arrowModel.renderToBuffer(pose,
								buffers.getBuffer(arrowModel.renderType(TippableArrowRenderer.NORMAL_ARROW_LOCATION)),
								light, OverlayTexture.NO_OVERLAY);
					});
		} catch (Exception e) {
			StuckArrowCore.unwind(poseStack, base);
			BetterArrowsMod.logOnce("Failed to render stuck arrows on " + state.getClass().getName(), e);
		}
	}
}
*///? } else if >=1.18.2 {
/*public class StuckArrowRenderLayer<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
	private final EntityRenderDispatcher dispatcher;
	private WeakReference<Arrow> dummyArrow = new WeakReference<>(null);

	public StuckArrowRenderLayer(RenderLayerParent<T, M> renderer, EntityRendererProvider.Context context) {
		super(renderer);
		this.dispatcher = context.getEntityRenderDispatcher();
	}

	@Override
	public void render(PoseStack poseStack, MultiBufferSource buffers, int light, T entity, float limbSwing,
			float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
		StuckArrowsAccess access = (StuckArrowsAccess) entity;
		List<StuckArrowClientCache.Entry> arrows = access.betterArrows$getStuckArrows();
		if (arrows.isEmpty()) {
			return;
		}

		PoseStack.Pose base = poseStack.last();
		try {
			StuckArrowCore.render(poseStack, arrows,
					Mth.lerp((double) partialTick, entity.xOld, entity.getX()),
					Mth.lerp((double) partialTick, entity.yOld, entity.getY()),
					Mth.lerp((double) partialTick, entity.zOld, entity.getZ()),
					renderedBodyRot(entity, partialTick), netHeadYaw, access.betterArrows$getRenderPass(),
					LegacyModelRoots.of(getParentModel()),
					pose -> drawArrow(pose, buffers, light, partialTick, Compat.level(entity)));
		} catch (Exception e) {
			StuckArrowCore.unwind(poseStack, base);
			BetterArrowsMod.logOnce("Failed to render stuck arrows on " + entity.getClass().getName(), e);
		}
	}

	private static float renderedBodyRot(LivingEntity entity, float partialTick) {
		float bodyRot = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
		if (entity.isPassenger() && entity.getVehicle() instanceof LivingEntity) {
			LivingEntity vehicle = (LivingEntity) entity.getVehicle();
			float headRot = Mth.rotLerp(partialTick, entity.yHeadRotO, entity.yHeadRot);
			bodyRot = Mth.rotLerp(partialTick, vehicle.yBodyRotO, vehicle.yBodyRot);
			float relative = Mth.wrapDegrees(headRot - bodyRot);
			if (relative < -85.0F) {
				relative = -85.0F;
			}
			if (relative >= 85.0F) {
				relative = 85.0F;
			}
			bodyRot = headRot - relative;
			if (relative * relative > 2500.0F) {
				bodyRot += relative * 0.2F;
			}
		}
		return bodyRot;
	}

	private void drawArrow(PoseStack poseStack, MultiBufferSource buffers, int light, float partialTick, Level level) {
		Arrow arrow = this.dummyArrow.get();
		if (arrow == null || Compat.level(arrow) != level) {
			arrow = new Arrow(EntityType.ARROW, level);
			this.dummyArrow = new WeakReference<>(arrow);
		}
		arrow.setYRot(90.0F);
		arrow.yRotO = 90.0F;
		arrow.setXRot(0.0F);
		arrow.xRotO = 0.0F;
		this.dispatcher.getRenderer(arrow).render(arrow, 0.0F, partialTick, poseStack, buffers, light);
	}
}
*///? } else {
/*public class StuckArrowRenderLayer<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
	private final EntityRenderDispatcher dispatcher;
	private WeakReference<Arrow> dummyArrow = new WeakReference<>(null);

	public StuckArrowRenderLayer(RenderLayerParent<T, M> renderer, EntityRenderDispatcher dispatcher) {
		super(renderer);
		this.dispatcher = dispatcher;
	}

	@Override
	public void render(PoseStack poseStack, MultiBufferSource buffers, int light, T entity, float limbSwing,
			float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
		StuckArrowsAccess access = (StuckArrowsAccess) entity;
		List<StuckArrowClientCache.Entry> arrows = access.betterArrows$getStuckArrows();
		if (arrows.isEmpty()) {
			return;
		}

		PoseStack.Pose base = poseStack.last();
		try {
			StuckArrowCore.render(poseStack, arrows,
					Mth.lerp((double) partialTick, entity.xOld, entity.getX()),
					Mth.lerp((double) partialTick, entity.yOld, entity.getY()),
					Mth.lerp((double) partialTick, entity.zOld, entity.getZ()),
					renderedBodyRot(entity, partialTick), netHeadYaw, access.betterArrows$getRenderPass(),
					LegacyModelRoots.of(getParentModel()),
					pose -> drawArrow(pose, buffers, light, partialTick, Compat.level(entity)));
		} catch (Exception e) {
			StuckArrowCore.unwind(poseStack, base);
			BetterArrowsMod.logOnce("Failed to render stuck arrows on " + entity.getClass().getName(), e);
		}
	}

	private static float renderedBodyRot(LivingEntity entity, float partialTick) {
		float bodyRot = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
		if (entity.isPassenger() && entity.getVehicle() instanceof LivingEntity) {
			LivingEntity vehicle = (LivingEntity) entity.getVehicle();
			float headRot = Mth.rotLerp(partialTick, entity.yHeadRotO, entity.yHeadRot);
			bodyRot = Mth.rotLerp(partialTick, vehicle.yBodyRotO, vehicle.yBodyRot);
			float relative = Mth.wrapDegrees(headRot - bodyRot);
			if (relative < -85.0F) {
				relative = -85.0F;
			}
			if (relative >= 85.0F) {
				relative = 85.0F;
			}
			bodyRot = headRot - relative;
			if (relative * relative > 2500.0F) {
				bodyRot += relative * 0.2F;
			}
		}
		return bodyRot;
	}

	private void drawArrow(PoseStack poseStack, MultiBufferSource buffers, int light, float partialTick, Level level) {
		Arrow arrow = this.dummyArrow.get();
		if (arrow == null || Compat.level(arrow) != level) {
			arrow = new Arrow(EntityType.ARROW, level);
			this.dummyArrow = new WeakReference<>(arrow);
		}
		arrow.yRot = 90.0F;
		arrow.yRotO = 90.0F;
		arrow.xRot = 0.0F;
		arrow.xRotO = 0.0F;
		this.dispatcher.getRenderer(arrow).render(arrow, 0.0F, partialTick, poseStack, buffers, light);
	}
}
*///? }
