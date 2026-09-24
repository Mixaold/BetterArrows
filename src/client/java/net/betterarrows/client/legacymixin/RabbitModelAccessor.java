package net.betterarrows.client.legacymixin;

// 1.21.1 node only - see AgeableListModelAccessor.
//? if <1.21.3 {
/*import net.minecraft.client.model.RabbitModel;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

// RabbitModel extends EntityModel directly and draws its twelve private parts itself, scaled even
// as an adult - see LegacyModelRoots.
@Mixin(RabbitModel.class)
public interface RabbitModelAccessor {
	@Accessor("leftRearFoot")
	ModelPart betterArrows$leftRearFoot();

	@Accessor("rightRearFoot")
	ModelPart betterArrows$rightRearFoot();

	@Accessor("leftHaunch")
	ModelPart betterArrows$leftHaunch();

	@Accessor("rightHaunch")
	ModelPart betterArrows$rightHaunch();

	@Accessor("body")
	ModelPart betterArrows$body();

	@Accessor("leftFrontLeg")
	ModelPart betterArrows$leftFrontLeg();

	@Accessor("rightFrontLeg")
	ModelPart betterArrows$rightFrontLeg();

	@Accessor("head")
	ModelPart betterArrows$head();

	@Accessor("rightEar")
	ModelPart betterArrows$rightEar();

	@Accessor("leftEar")
	ModelPart betterArrows$leftEar();

	@Accessor("tail")
	ModelPart betterArrows$tail();

	@Accessor("nose")
	ModelPart betterArrows$nose();
}
*///? }
