package net.betterarrows.client.legacymixin;

// 1.21.1 node only - see AgeableListModelAccessor.
//? if <1.21.3 {
/*import net.minecraft.client.model.AgeableHierarchicalModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

// AgeableHierarchicalModel#renderToBuffer (javap -c): while young, scale(youngScaleFactor) and
// translate(0, bodyYOffset / 16, 0) before drawing root().
@Mixin(AgeableHierarchicalModel.class)
public interface AgeableHierarchicalModelAccessor {
	@Accessor("youngScaleFactor")
	float betterArrows$youngScaleFactor();

	@Accessor("bodyYOffset")
	float betterArrows$bodyYOffset();
}
*///? }
