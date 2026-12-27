package net.betterarrows.client.legacymixin;

//? if <1.21.3 && >=1.18.2 {
/*import net.minecraft.client.model.RabbitModel;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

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
*///? } else if <1.18.2 {
/*import net.minecraft.client.model.RabbitModel;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(RabbitModel.class)
public interface RabbitModelAccessor {
	@Accessor("rearFootLeft")
	ModelPart betterArrows$leftRearFoot();

	@Accessor("rearFootRight")
	ModelPart betterArrows$rightRearFoot();

	@Accessor("haunchLeft")
	ModelPart betterArrows$leftHaunch();

	@Accessor("haunchRight")
	ModelPart betterArrows$rightHaunch();

	@Accessor("body")
	ModelPart betterArrows$body();

	@Accessor("frontLegLeft")
	ModelPart betterArrows$leftFrontLeg();

	@Accessor("frontLegRight")
	ModelPart betterArrows$rightFrontLeg();

	@Accessor("head")
	ModelPart betterArrows$head();

	@Accessor("earRight")
	ModelPart betterArrows$rightEar();

	@Accessor("earLeft")
	ModelPart betterArrows$leftEar();

	@Accessor("tail")
	ModelPart betterArrows$tail();

	@Accessor("nose")
	ModelPart betterArrows$nose();
}
*///? }
