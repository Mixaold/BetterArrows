package net.betterarrows.client.legacymixin;

// 1.21.1 node only - see AgeableListModelAccessor.
//? if <1.21.3 {
/*import net.minecraft.client.model.LlamaModel;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

// LlamaModel extends EntityModel directly and draws its eight private parts itself, with its own
// baby transforms - see LegacyModelRoots.
@Mixin(LlamaModel.class)
public interface LlamaModelAccessor {
	@Accessor("head")
	ModelPart betterArrows$head();

	@Accessor("body")
	ModelPart betterArrows$body();

	@Accessor("rightHindLeg")
	ModelPart betterArrows$rightHindLeg();

	@Accessor("leftHindLeg")
	ModelPart betterArrows$leftHindLeg();

	@Accessor("rightFrontLeg")
	ModelPart betterArrows$rightFrontLeg();

	@Accessor("leftFrontLeg")
	ModelPart betterArrows$leftFrontLeg();

	@Accessor("rightChest")
	ModelPart betterArrows$rightChest();

	@Accessor("leftChest")
	ModelPart betterArrows$leftChest();
}
*///? }
