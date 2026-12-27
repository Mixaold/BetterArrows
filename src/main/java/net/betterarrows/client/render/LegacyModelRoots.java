package net.betterarrows.client.render;

//? if <1.21.3 {
/*import com.mojang.blaze3d.vertex.PoseStack;
import net.betterarrows.client.legacymixin.AgeableListModelAccessor;
import net.betterarrows.client.legacymixin.LlamaModelAccessor;
import net.betterarrows.client.legacymixin.RabbitModelAccessor;
import net.betterarrows.client.legacymixin.TurtleModelAccessor;
import net.minecraft.client.model.AgeableListModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.ListModel;
import net.minecraft.client.model.LlamaModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.RabbitModel;
import net.minecraft.client.model.TurtleModel;
import net.minecraft.client.model.geom.ModelPart;
*///? }
//? if <1.21.3 && >=1.18.2 {
/*import net.minecraft.client.model.HierarchicalModel;
*///? }
//? if <1.21.3 && >=1.20.1 {
/*import net.betterarrows.client.legacymixin.AgeableHierarchicalModelAccessor;
import net.minecraft.client.model.AgeableHierarchicalModel;
import net.minecraft.client.model.CamelModel;
*///? }

//? if <1.21.3 {
/*final class LegacyModelRoots {
	private LegacyModelRoots() {
	}

	static StuckArrowCore.ModelRoots of(EntityModel<?> model) {
		return (poseStack, visitor) -> forEachRoot(model, poseStack, visitor);
	}

	private static void forEachRoot(EntityModel<?> model, PoseStack poseStack, StuckArrowCore.RootVisitor visitor) {
		if (tryModernHierarchical(model, poseStack, visitor)) {
			return;
		}
		if (model instanceof AgeableListModel<?>) {
			visitAgeableList((AgeableListModel<?>) model, poseStack, visitor);
		} else if (model instanceof ListModel<?>) {
			ListModel<?> list = (ListModel<?>) model;
			int index = 0;
			for (ModelPart part : list.parts()) {
				if (!visitor.visit(part, "/#" + index++)) {
					return;
				}
			}
		} else if (model instanceof LlamaModel<?>) {
			visitLlama((LlamaModel<?>) model, poseStack, visitor);
		} else if (model instanceof RabbitModel<?>) {
			visitRabbit((RabbitModel<?>) model, poseStack, visitor);
		}
	}

	private static boolean tryModernHierarchical(EntityModel<?> model, PoseStack poseStack, StuckArrowCore.RootVisitor visitor) {
		return tryCamelOrAgeableHierarchical(model, poseStack, visitor) || tryHierarchical(model, visitor);
	}

	private static void visitAgeableList(AgeableListModel<?> list, PoseStack poseStack, StuckArrowCore.RootVisitor visitor) {
		AgeableListModelAccessor accessor = (AgeableListModelAccessor) list;
		boolean eggShift = list instanceof TurtleModel<?>
				&& ((TurtleModelAccessor) list).betterArrows$eggBelly().visible;
		if (eggShift) {
			poseStack.pushPose();
			poseStack.translate(0.0, -0.08, 0.0);
		}

		int[] index = { 0 };
		boolean young = list.young;
		if (young) {
			poseStack.pushPose();
			if (accessor.betterArrows$scaleHead()) {
				float headScale = 1.5F / accessor.betterArrows$babyHeadScale();
				poseStack.scale(headScale, headScale, headScale);
			}
			poseStack.translate(0.0, accessor.betterArrows$babyYHeadOffset() / 16.0F,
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
				poseStack.translate(0.0, accessor.betterArrows$bodyYOffset() / 16.0F, 0.0);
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
			String path = list instanceof HumanoidModel<?> ? humanoidPath((HumanoidModel<?>) list, part) : null;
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
		if (model instanceof PlayerModel<?>) {
			PlayerModel<?> player = (PlayerModel<?>) model;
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
		poseStack.translate(0.0, 1.3125, 0.22);
		boolean more = visitor.visit(parts.betterArrows$head(), "/head");
		poseStack.popPose();
		if (!more) {
			return;
		}

		poseStack.pushPose();
		poseStack.scale(0.625F, 0.45454544F, 0.45454544F);
		poseStack.translate(0.0, 2.0625, 0.0);
		more = visitor.visit(parts.betterArrows$body(), "/body");
		poseStack.popPose();
		if (!more) {
			return;
		}

		poseStack.pushPose();
		poseStack.scale(0.45454544F, 0.41322312F, 0.45454544F);
		poseStack.translate(0.0, 2.0625, 0.0);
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

	private static void visitRabbit(RabbitModel<?> rabbit, PoseStack poseStack, StuckArrowCore.RootVisitor visitor) {
		RabbitModelAccessor parts = (RabbitModelAccessor) rabbit;
		if (!rabbit.young) {
			poseStack.pushPose();
			poseStack.scale(0.6F, 0.6F, 0.6F);
			poseStack.translate(0.0, 1.0, 0.0);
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
		poseStack.translate(0.0, 1.375, 0.125);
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
		poseStack.translate(0.0, 2.25, 0.0);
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
*///? }
//? if <1.21.3 && >=1.20.1 {
/*	private static boolean tryCamelOrAgeableHierarchical(EntityModel<?> model, PoseStack poseStack, StuckArrowCore.RootVisitor visitor) {
		if (model instanceof CamelModel<?>) {
			CamelModel<?> camel = (CamelModel<?>) model;
			if (camel.young) {
				poseStack.pushPose();
				poseStack.scale(0.45F, 0.45F, 0.45F);
				poseStack.translate(0.0F, 1.834375F, 0.0F);
				visitor.visit(camel.root(), "");
				poseStack.popPose();
			} else {
				visitor.visit(camel.root(), "");
			}
			return true;
		}
		if (model instanceof AgeableHierarchicalModel<?>) {
			AgeableHierarchicalModel<?> ageable = (AgeableHierarchicalModel<?>) model;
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
			return true;
		}
		return false;
	}
*///? } else if <1.21.3 {
/*	private static boolean tryCamelOrAgeableHierarchical(EntityModel<?> model, PoseStack poseStack, StuckArrowCore.RootVisitor visitor) {
		return false;
	}
*///? }
//? if <1.21.3 && >=1.18.2 {
/*	private static boolean tryHierarchical(EntityModel<?> model, StuckArrowCore.RootVisitor visitor) {
		if (model instanceof HierarchicalModel<?>) {
			visitor.visit(((HierarchicalModel<?>) model).root(), "");
			return true;
		}
		return false;
	}
}
*///? } else if <1.21.3 {
/*	private static boolean tryHierarchical(EntityModel<?> model, StuckArrowCore.RootVisitor visitor) {
		return false;
	}
}
*///? }
