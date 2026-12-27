package net.betterarrows.client.legacymixin;

//? if <1.21.3 && >=1.18.2 {
/*import net.minecraft.client.model.AgeableListModel;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AgeableListModel.class)
public interface AgeableListModelAccessor {
	@Invoker("headParts")
	Iterable<ModelPart> betterArrows$headParts();

	@Invoker("bodyParts")
	Iterable<ModelPart> betterArrows$bodyParts();

	@Accessor("scaleHead")
	boolean betterArrows$scaleHead();

	@Accessor("babyYHeadOffset")
	float betterArrows$babyYHeadOffset();

	@Accessor("babyZHeadOffset")
	float betterArrows$babyZHeadOffset();

	@Accessor("babyHeadScale")
	float betterArrows$babyHeadScale();

	@Accessor("babyBodyScale")
	float betterArrows$babyBodyScale();

	@Accessor("bodyYOffset")
	float betterArrows$bodyYOffset();
}
*///? } else if <1.18.2 {
/*import net.minecraft.client.model.AgeableListModel;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AgeableListModel.class)
public interface AgeableListModelAccessor {
	@Invoker("headParts")
	Iterable<ModelPart> betterArrows$headParts();

	@Invoker("bodyParts")
	Iterable<ModelPart> betterArrows$bodyParts();

	@Accessor("scaleHead")
	boolean betterArrows$scaleHead();

	@Accessor("yHeadOffset")
	float betterArrows$babyYHeadOffset();

	@Accessor("zHeadOffset")
	float betterArrows$babyZHeadOffset();

	@Accessor("babyHeadScale")
	float betterArrows$babyHeadScale();

	@Accessor("babyBodyScale")
	float betterArrows$babyBodyScale();

	@Accessor("bodyYOffset")
	float betterArrows$bodyYOffset();
}
*///? }
