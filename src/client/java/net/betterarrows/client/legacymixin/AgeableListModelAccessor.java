package net.betterarrows.client.legacymixin;

// 1.21.1 node only (Minecraft 1.21 - 1.21.1), listed in betterarrows.legacy.client.mixins.json, which
// only that node's jar ships. AgeableListModel is gone from 1.21.2 on, where every model is one tree
// under Model#root(). See net.betterarrows.client.render.LegacyModelRoots.
//? if <1.21.3 {
/*import net.minecraft.client.model.AgeableListModel;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

// The two part lists AgeableListModel#renderToBuffer draws, and the baby transforms it applies to
// each (javap -c: head list under scale(1.5 / babyHeadScale) if scaleHead, then translate(0,
// babyYHeadOffset / 16, babyZHeadOffset / 16); body list under scale(1 / babyBodyScale), then
// translate(0, bodyYOffset / 16, 0); both only while young).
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
*///? }
