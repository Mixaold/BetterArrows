package net.betterarrows.client.render;

// 1.21.1 node only (Minecraft 1.21 - 1.21.1). From 1.21.2 on every entity model is a single tree
// under Model#root() and StuckArrowCore.singleRoot is all it takes.
//
// On 1.21.1 there is no Model#root(). Each model base class keeps its parts its own way and draws
// them its own way in renderToBuffer, often under a transform of its own (the baby scaling above
// all). The walk in StuckArrowCore must see each part under exactly the pose it is DRAWN with, or
// a frozen offset is frozen against the wrong place - so this reproduces, per base class, what its
// renderToBuffer does before handing each top-level part to ModelPart#render. Every constant and
// every order below is copied from javap -c of the 1.21.1 class named beside it.
//
// Part paths follow the scheme the walk uses for children ("/name", "/name/child"). Top-level parts
// have no name on this version (nothing stores one), so they are named after the part vanilla 1.21.2
// made of them where the model exposes it (HumanoidModel/PlayerModel: "/head", "/head/hat",
// "/body/jacket", ...; llama and rabbit parts by their layer names), and "/#<n>" by drawing order
// otherwise. The names matter twice: a path must come out the same every frame (it is what a frozen
// resolution is matched on), and its depth is what DEPTH_PENALTY counts - naming the hat "/head/hat"
// keeps the head bone preferred over its inflated shell exactly as on later versions, where the hat
// really is the head's child.
//? if <1.21.3 {
/*import com.mojang.blaze3d.vertex.PoseStack;
import net.betterarrows.client.legacymixin.AgeableHierarchicalModelAccessor;
import net.betterarrows.client.legacymixin.AgeableListModelAccessor;
import net.betterarrows.client.legacymixin.LlamaModelAccessor;
import net.betterarrows.client.legacymixin.RabbitModelAccessor;
import net.betterarrows.client.legacymixin.TurtleModelAccessor;
import net.minecraft.client.model.AgeableHierarchicalModel;
import net.minecraft.client.model.AgeableListModel;
import net.minecraft.client.model.CamelModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.ListModel;
import net.minecraft.client.model.LlamaModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.RabbitModel;
import net.minecraft.client.model.TurtleModel;
import net.minecraft.client.model.geom.ModelPart;

final class LegacyModelRoots {
	private LegacyModelRoots() {
	}

	static StuckArrowCore.ModelRoots of(EntityModel<?> model) {
		return (poseStack, visitor) -> forEachRoot(model, poseStack, visitor);
	}

	// A model class this does not know (a mod's own EntityModel subclass that is none of the base
	// classes below) yields no parts: its arrows stay unresolved and invisible, the same outcome as
	// a model with no cubes on any later version.
	private static void forEachRoot(EntityModel<?> model, PoseStack poseStack, StuckArrowCore.RootVisitor visitor) {
		if (model instanceof CamelModel<?> camel) {
			// CamelModel#renderToBuffer: while young, scale 0.45 and translate (0, 1.834375, 0).
			if (camel.young) {
				poseStack.pushPose();
				poseStack.scale(0.45F, 0.45F, 0.45F);
				poseStack.translate(0.0F, 1.834375F, 0.0F);
				visitor.visit(camel.root(), "");
				poseStack.popPose();
			} else {
				visitor.visit(camel.root(), "");
			}
		} else if (model instanceof AgeableHierarchicalModel<?> ageable) {
			// AgeableHierarchicalModel#renderToBuffer (armadillo, sniffer).
			if (ageable.young) {
				AgeableHierarchicalModelAccessor accessor = (AgeableHierarchicalModelAccessor) ageable;
				float scale = accessor.betterArrows$youngScaleFactor();
				poseStack.pushPose();
				poseStack.scale(scale, scale, scale);
				poseStack.translate(0.0F, accessor.betterArrows$bodyYOffset() / 16.0F, 0.0F);
				visitor.visit(ageable.root(), "");
				poseStack.popPose();
			} else {
				visitor.visit(ageable.root(), "");
			}
		} else if (model instanceof HierarchicalModel<?> hierarchical) {
			// HierarchicalModel#renderToBuffer: root().render(...), nothing else. The same shape every
			// model has from 1.21.2 on. (ColorableHierarchicalModel only tints.)
			visitor.visit(hierarchical.root(), "");
		} else if (model instanceof AgeableListModel<?> list) {
			visitAgeableList(list, poseStack, visitor);
		} else if (model instanceof ListModel<?> list) {
			// ListModel#renderToBuffer: parts() in order, no transform (shulker, boats).
			int index = 0;
			for (ModelPart part : list.parts()) {
				if (!visitor.visit(part, "/#" + index++)) {
					return;
				}
			}
		} else if (model instanceof LlamaModel<?> llama) {
			visitLlama(llama, poseStack, visitor);
		} else if (model instanceof RabbitModel<?> rabbit) {
			visitRabbit(rabbit, poseStack, visitor);
		}
	}

	// AgeableListModel#renderToBuffer: headParts() then bodyParts(); while young the head list under
	// scale(1.5 / babyHeadScale) (only if scaleHead) then translate(0, babyYHeadOffset / 16,
	// babyZHeadOffset / 16), the body list under scale(1 / babyBodyScale) then translate(0,
	// bodyYOffset / 16, 0). TurtleModel wraps the whole call in translate(0, -0.08, 0) while its egg
	// belly shows. (ColorableAgeableListModel only tints.) Players, every humanoid, the quadrupeds,
	// bee, chicken, fox, hoglin, horse, ocelot, axolotl, tadpole, wolf.
	private static void visitAgeableList(AgeableListModel<?> list, PoseStack poseStack, StuckArrowCore.RootVisitor visitor) {
		AgeableListModelAccessor accessor = (AgeableListModelAccessor) list;
		boolean eggShift = list instanceof TurtleModel<?> turtle
				&& ((TurtleModelAccessor) turtle).betterArrows$eggBelly().visible;
		if (eggShift) {
			poseStack.pushPose();
			poseStack.translate(0.0F, -0.08F, 0.0F);
		}

		int[] index = { 0 };
		boolean young = list.young;
		if (young) {
			poseStack.pushPose();
			if (accessor.betterArrows$scaleHead()) {
				float headScale = 1.5F / accessor.betterArrows$babyHeadScale();
				poseStack.scale(headScale, headScale, headScale);
			}
			poseStack.translate(0.0F, accessor.betterArrows$babyYHeadOffset() / 16.0F,
					accessor.betterArrows$babyZHeadOffset() / 16.0F);
		}
		boolean more = visitParts(list, accessor.betterArrows$headParts(), index, visitor);
		if (young) {
			poseStack.popPose();
		}

		if (more) {
			if (young) {
				poseStack.pushPose();
				float bodyScale = 1.0F / accessor.betterArrows$babyBodyScale();
				poseStack.scale(bodyScale, bodyScale, bodyScale);
				poseStack.translate(0.0F, accessor.betterArrows$bodyYOffset() / 16.0F, 0.0F);
			}
			visitParts(list, accessor.betterArrows$bodyParts(), index, visitor);
			if (young) {
				poseStack.popPose();
			}
		}

		if (eggShift) {
			poseStack.popPose();
		}
	}

	private static boolean visitParts(AgeableListModel<?> list, Iterable<ModelPart> parts, int[] index,
			StuckArrowCore.RootVisitor visitor) {
		for (ModelPart part : parts) {
			String path = list instanceof HumanoidModel<?> humanoid ? humanoidPath(humanoid, part) : null;
			if (path == null) {
				path = "/#" + index[0];
			}
			index[0]++;
			if (!visitor.visit(part, path)) {
				return false;
			}
		}
		return true;
	}

	// The names these parts have from 1.21.2 on, where the overlays became children of the part
	// they cover (javap -c HumanoidModel/PlayerModel.<init> on 1.21.3: hat = head.getChild("hat"),
	// jacket = body.getChild("jacket"), left_sleeve = leftArm.getChild("left_sleeve"), ...). On
	// 1.21.1 setupAnim copies each overlay's pose from that part, so the draw is the same.
	private static String humanoidPath(HumanoidModel<?> model, ModelPart part) {
		if (part == model.head) {
			return "/head";
		}
		if (part == model.hat) {
			return "/head/hat";
		}
		if (part == model.body) {
			return "/body";
		}
		if (part == model.rightArm) {
			return "/right_arm";
		}
		if (part == model.leftArm) {
			return "/left_arm";
		}
		if (part == model.rightLeg) {
			return "/right_leg";
		}
		if (part == model.leftLeg) {
			return "/left_leg";
		}
		if (model instanceof PlayerModel<?> player) {
			if (part == player.jacket) {
				return "/body/jacket";
			}
			if (part == player.rightSleeve) {
				return "/right_arm/right_sleeve";
			}
			if (part == player.leftSleeve) {
				return "/left_arm/left_sleeve";
			}
			if (part == player.rightPants) {
				return "/right_leg/right_pants";
			}
			if (part == player.leftPants) {
				return "/left_leg/left_pants";
			}
		}
		return null;
	}

	// LlamaModel#renderToBuffer. Adult: head, body, right/left hind leg, right/left front leg,
	// right/left chest, no transform. Young: the head under scale(0.71428573, 0.64935064, 0.7936508)
	// + translate(0, 1.3125, 0.22); the body under scale(0.625, 0.45454544, 0.45454544) + translate(0,
	// 2.0625, 0); legs and chests under scale(0.45454544, 0.41322312, 0.45454544) + translate(0, 2.0625, 0).
	private static void visitLlama(LlamaModel<?> llama, PoseStack poseStack, StuckArrowCore.RootVisitor visitor) {
		LlamaModelAccessor parts = (LlamaModelAccessor) llama;
		if (!llama.young) {
			if (visitor.visit(parts.betterArrows$head(), "/head")
					&& visitor.visit(parts.betterArrows$body(), "/body")) {
				visitLlamaLegs(parts, visitor);
			}
			return;
		}

		poseStack.pushPose();
		poseStack.scale(0.71428573F, 0.64935064F, 0.7936508F);
		poseStack.translate(0.0F, 1.3125F, 0.22F);
		boolean more = visitor.visit(parts.betterArrows$head(), "/head");
		poseStack.popPose();
		if (!more) {
			return;
		}

		poseStack.pushPose();
		poseStack.scale(0.625F, 0.45454544F, 0.45454544F);
		poseStack.translate(0.0F, 2.0625F, 0.0F);
		more = visitor.visit(parts.betterArrows$body(), "/body");
		poseStack.popPose();
		if (!more) {
			return;
		}

		poseStack.pushPose();
		poseStack.scale(0.45454544F, 0.41322312F, 0.45454544F);
		poseStack.translate(0.0F, 2.0625F, 0.0F);
		visitLlamaLegs(parts, visitor);
		poseStack.popPose();
	}

	private static void visitLlamaLegs(LlamaModelAccessor parts, StuckArrowCore.RootVisitor visitor) {
		boolean more = visitor.visit(parts.betterArrows$rightHindLeg(), "/right_hind_leg")
				&& visitor.visit(parts.betterArrows$leftHindLeg(), "/left_hind_leg")
				&& visitor.visit(parts.betterArrows$rightFrontLeg(), "/right_front_leg")
				&& visitor.visit(parts.betterArrows$leftFrontLeg(), "/left_front_leg")
				&& visitor.visit(parts.betterArrows$rightChest(), "/right_chest");
		if (more) {
			visitor.visit(parts.betterArrows$leftChest(), "/left_chest");
		}
	}

	// RabbitModel#renderToBuffer - scaled even as an adult. Adult: every part under scale(0.6) +
	// translate(0, 1, 0), in the order left/right hind foot, left/right haunch, body, left/right front
	// leg, head, right/left ear, tail, nose. Young: head, left ear, right ear, nose under
	// scale(0.56666666) + translate(0, 1.375, 0.125); then hind feet, haunches, body, front legs and
	// tail under scale(0.4) + translate(0, 2.25, 0).
	private static void visitRabbit(RabbitModel<?> rabbit, PoseStack poseStack, StuckArrowCore.RootVisitor visitor) {
		RabbitModelAccessor parts = (RabbitModelAccessor) rabbit;
		if (!rabbit.young) {
			poseStack.pushPose();
			poseStack.scale(0.6F, 0.6F, 0.6F);
			poseStack.translate(0.0F, 1.0F, 0.0F);
			boolean more = visitRabbitBody(parts, visitor)
					&& visitor.visit(parts.betterArrows$head(), "/head")
					&& visitor.visit(parts.betterArrows$rightEar(), "/right_ear")
					&& visitor.visit(parts.betterArrows$leftEar(), "/left_ear")
					&& visitor.visit(parts.betterArrows$tail(), "/tail");
			if (more) {
				visitor.visit(parts.betterArrows$nose(), "/nose");
			}
			poseStack.popPose();
			return;
		}

		poseStack.pushPose();
		poseStack.scale(0.56666666F, 0.56666666F, 0.56666666F);
		poseStack.translate(0.0F, 1.375F, 0.125F);
		boolean more = visitor.visit(parts.betterArrows$head(), "/head")
				&& visitor.visit(parts.betterArrows$leftEar(), "/left_ear")
				&& visitor.visit(parts.betterArrows$rightEar(), "/right_ear")
				&& visitor.visit(parts.betterArrows$nose(), "/nose");
		poseStack.popPose();
		if (!more) {
			return;
		}

		poseStack.pushPose();
		poseStack.scale(0.4F, 0.4F, 0.4F);
		poseStack.translate(0.0F, 2.25F, 0.0F);
		if (visitRabbitBody(parts, visitor)) {
			visitor.visit(parts.betterArrows$tail(), "/tail");
		}
		poseStack.popPose();
	}

	private static boolean visitRabbitBody(RabbitModelAccessor parts, StuckArrowCore.RootVisitor visitor) {
		return visitor.visit(parts.betterArrows$leftRearFoot(), "/left_hind_foot")
				&& visitor.visit(parts.betterArrows$rightRearFoot(), "/right_hind_foot")
				&& visitor.visit(parts.betterArrows$leftHaunch(), "/left_haunch")
				&& visitor.visit(parts.betterArrows$rightHaunch(), "/right_haunch")
				&& visitor.visit(parts.betterArrows$body(), "/body")
				&& visitor.visit(parts.betterArrows$leftFrontLeg(), "/left_front_leg")
				&& visitor.visit(parts.betterArrows$rightFrontLeg(), "/right_front_leg");
	}
}
*///? }
