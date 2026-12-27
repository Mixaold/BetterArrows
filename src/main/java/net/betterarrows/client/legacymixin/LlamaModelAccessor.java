package net.betterarrows.client.legacymixin;

//? if <1.21.3 && >=1.18.2 {
/*import net.minecraft.client.model.LlamaModel;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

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
*///? } else if <1.18.2 {
/*import net.minecraft.client.model.LlamaModel;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LlamaModel.class)
public interface LlamaModelAccessor {
	@Accessor("head")
	ModelPart betterArrows$head();

	@Accessor("body")
	ModelPart betterArrows$body();

	@Accessor("leg0")
	ModelPart betterArrows$rightHindLeg();

	@Accessor("leg1")
	ModelPart betterArrows$leftHindLeg();

	@Accessor("leg2")
	ModelPart betterArrows$rightFrontLeg();

	@Accessor("leg3")
	ModelPart betterArrows$leftFrontLeg();

	@Accessor("chest1")
	ModelPart betterArrows$rightChest();

	@Accessor("chest2")
	ModelPart betterArrows$leftChest();
}
*///? }
