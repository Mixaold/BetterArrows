package net.betterarrows.client.legacymixin;

// 1.21.1 node only - see AgeableListModelAccessor.
//? if <1.21.3 {
/*import net.minecraft.client.model.TurtleModel;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

// TurtleModel#renderToBuffer (javap -c): while eggBelly is visible, the whole model is drawn
// translated by (0, -0.08, 0).
@Mixin(TurtleModel.class)
public interface TurtleModelAccessor {
	@Accessor("eggBelly")
	ModelPart betterArrows$eggBelly();
}
*///? }
