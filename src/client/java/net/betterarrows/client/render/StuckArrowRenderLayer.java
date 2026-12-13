package net.betterarrows.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.betterarrows.BetterArrowsMod;
import net.betterarrows.client.StuckArrowClientCache;
import net.betterarrows.client.state.StuckArrowsAccess;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;

import java.util.List;
//? if >=1.21.11 {
import net.minecraft.client.model.object.projectile.ArrowModel;
//? } elif >=1.21.3 {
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.lang.ref.WeakReference;
*///? }

/**
 * The render layer that draws stuck arrows, attached to every living-entity renderer. All the
 * placement math is in {@link StuckArrowCore} - read that class's javadoc first. This class is only
 * the per-Minecraft-version adapter around it, one branch per rendering generation:
 *
 * <ul>
 *   <li><b>26.2</b> - render states, {@code submit} into a {@code SubmitNodeCollector}; the arrow
 *       model is submitted with its texture. This is the original 1.0 code.</li>
 *   <li><b>1.21.10 / 1.21.11</b> - the same collector architecture, but without the texture
 *       overload of {@code submitModel}: the render type is the one the 26.2 overload itself
 *       resolves, {@code Model#renderType(texture)}.</li>
 *   <li><b>1.21.2 - 1.21.8</b> - render states, but immediate-mode {@code render} into a
 *       {@code MultiBufferSource}; the arrow model is drawn with exactly what the 26.2 collector
 *       does for it ({@code setupAnim}, then {@code renderToBuffer} in its own render type).</li>
 *   <li><b>1.21 / 1.21.1</b> - no render states and no arrow model: the layer gets the live entity,
 *       the model's parts come from {@link LegacyModelRoots}, and the arrow is drawn the way
 *       vanilla's own {@code ArrowLayer} draws one on that version - through the arrow entity
 *       renderer, with a dummy arrow.</li>
 * </ul>
 */
//? if >=26.1 {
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

		// This mod is cosmetic; nothing it can get wrong about one entity's model is worth taking
		// the whole render loop down for. Anything unexpected - a mod-supplied model whose
		// structure breaks an assumption here - degrades to "no arrow drawn on this entity".
		// Only if the pose stack is left as it was found, though - see StuckArrowCore#unwind.
		PoseStack.Pose base = poseStack.last();
		try {
			StuckArrowCore.render(poseStack, arrows, state.x, state.y, state.z, state.bodyRot, state.yRot,
					((StuckArrowsAccess) state).betterArrows$getRenderPass(),
					StuckArrowCore.singleRoot(getParentModel().root()),
					//? if >=26.3 {
					/*pose -> collector.submitModel(
							arrowModel,
							arrowRenderState,
							pose,
							ARROW_TEXTURE,
							light,
							OverlayTexture.NO_OVERLAY,
							state.outlineColor)
					*///? } else {
					pose -> collector.submitModel(
							arrowModel,
							arrowRenderState,
							pose,
							ARROW_TEXTURE,
							light,
							OverlayTexture.NO_OVERLAY,
							state.outlineColor,
							null)
					//? }
			);
		} catch (Exception e) {
			StuckArrowCore.unwind(poseStack, base);
			BetterArrowsMod.logOnce("Failed to render stuck arrows on " + state.getClass().getName(), e);
		}
	}
}
//? } elif >=1.21.10 {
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

		// Cosmetic mod: any failure degrades to "no arrow drawn on this entity" - see the 26.2 branch.
		PoseStack.Pose base = poseStack.last();
		try {
			StuckArrowCore.render(poseStack, arrows, state.x, state.y, state.z, state.bodyRot, state.yRot,
					((StuckArrowsAccess) state).betterArrows$getRenderPass(),
					StuckArrowCore.singleRoot(getParentModel().root()),
					// No texture overload of submitModel before 26.2. The 26.2 one is a default method
					// that does exactly this: model.renderType(texture), then the RenderType overload
					// with the same light/overlay/outline arguments (javap -c OrderedSubmitNodeCollector).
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
*///? } elif >=1.21.3 {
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

		// Cosmetic mod: any failure degrades to "no arrow drawn on this entity" - see the 26.2 branch.
		PoseStack.Pose base = poseStack.last();
		try {
			StuckArrowCore.render(poseStack, arrows, state.x, state.y, state.z, state.bodyRot, state.yRot,
					((StuckArrowsAccess) state).betterArrows$getRenderPass(),
					StuckArrowCore.singleRoot(getParentModel().root()),
					pose -> {
						// Immediate mode: what the 26.2 collector later does with a submitted model
						// (ModelFeatureRenderer#prepareModel: setupAnim, then renderToBuffer in the
						// model's own render type for the texture, untinted), done here and now. The
						// buffers are the ones this entity is drawn into, so a glowing entity's outline
						// buffer outlines the arrow too - what state.outlineColor does on 26.2.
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
*///? } else {
/*public class StuckArrowRenderLayer<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
	private final EntityRenderDispatcher dispatcher;

	// One dummy arrow per level, reused for every draw (vanilla's ArrowLayer builds a new one per
	// arrow per frame). Weak, so a level left behind on disconnect is not kept alive by it.
	private WeakReference<Arrow> dummyArrow = new WeakReference<>(null);

	public StuckArrowRenderLayer(RenderLayerParent<T, M> renderer, EntityRendererProvider.Context context) {
		super(renderer);
		this.dispatcher = context.getEntityRenderDispatcher();
	}

	@Override
	public void render(PoseStack poseStack, MultiBufferSource buffers, int light, T entity, float limbSwing,
			float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
		// No render state on this version: the list and the pass token are stamped on the entity
		// itself when LivingEntityRenderer#render begins (LivingEntityRendererExtractStateMixin).
		StuckArrowsAccess access = (StuckArrowsAccess) entity;
		List<StuckArrowClientCache.Entry> arrows = access.betterArrows$getStuckArrows();
		if (arrows.isEmpty()) {
			return;
		}

		// Cosmetic mod: any failure degrades to "no arrow drawn on this entity" - see the 26.2 branch.
		PoseStack.Pose base = poseStack.last();
		try {
			// Position and body yaw exactly as this version's renderers compute them for this frame:
			// LevelRenderer#renderEntity lerps xOld..getX(), LivingEntityRenderer#render derives the
			// body yaw it rotates the model by (renderedBodyRot). Those are what a render state
			// carries on later versions (state.x/y/z, state.bodyRot).
			StuckArrowCore.render(poseStack, arrows,
					Mth.lerp((double) partialTick, entity.xOld, entity.getX()),
					Mth.lerp((double) partialTick, entity.yOld, entity.getY()),
					Mth.lerp((double) partialTick, entity.zOld, entity.getZ()),
					renderedBodyRot(entity, partialTick), netHeadYaw, access.betterArrows$getRenderPass(),
					LegacyModelRoots.of(getParentModel()),
					pose -> drawArrow(pose, buffers, light, partialTick, entity.level()));
		} catch (Exception e) {
			StuckArrowCore.unwind(poseStack, base);
			BetterArrowsMod.logOnce("Failed to render stuck arrows on " + entity.getClass().getName(), e);
		}
	}

	// LivingEntityRenderer#render (1.21.1, javap -c offsets 40-190): the entity's own lerped body
	// yaw, or - riding a living mount - the head yaw clamped to 85 degrees either side of the
	// mount's body, plus a fifth of the excess past 50 degrees. The same thing later versions store
	// as LivingEntityRenderState#bodyRot (solveBodyRot).
	private static float renderedBodyRot(LivingEntity entity, float partialTick) {
		float bodyRot = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
		if (entity.isPassenger() && entity.getVehicle() instanceof LivingEntity vehicle) {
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

	// There is no ArrowModel on this version: ArrowRenderer draws the arrow itself, from the
	// arrow entity, and vanilla's own ArrowLayer draws a stuck arrow by rendering a dummy Arrow.
	// Same here. ArrowRenderer applies Y(yRot - 90) then Z(xRot) and then the geometry that
	// 1.21.2 turned into ArrowModel unchanged (X 45 degrees, scale 0.05625 = 0.9/16, the 16x4 cross
	// quads and the 4x4 back quad at -11 pixels). yRot 90 / xRot 0 make both of those rotations the
	// identity, so what is drawn is the bare arrow geometry with +X along the flight direction -
	// exactly what the other branches draw with ArrowModel. The texture is the untipped arrow
	// (a fresh arrow has no potion colour) in RenderType.entityCutout, as ArrowModel's is. The
	// dummy is never ticked, so it never shakes. Called through the renderer rather than
	// EntityRenderDispatcher#render so no hitbox, shadow or fire is drawn for it.
	private void drawArrow(PoseStack poseStack, MultiBufferSource buffers, int light, float partialTick, Level level) {
		Arrow arrow = this.dummyArrow.get();
		if (arrow == null || arrow.level() != level) {
			arrow = new Arrow(level, 0.0, 0.0, 0.0, ItemStack.EMPTY, null);
			this.dummyArrow = new WeakReference<>(arrow);
		}
		arrow.setYRot(90.0F);
		arrow.yRotO = 90.0F;
		arrow.setXRot(0.0F);
		arrow.xRotO = 0.0F;
		this.dispatcher.getRenderer(arrow).render(arrow, 0.0F, partialTick, poseStack, buffers, light);
	}
}
*///? }
