package net.betterarrows.client.mixin;

import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

//? if >=1.18.2 {
import java.util.List;
import java.util.Map;
//? } else {
/*import it.unimi.dsi.fastutil.objects.ObjectList;
*///? }

@Mixin(ModelPart.class)
public interface ModelPartAccessor {
	//? if >=1.18.2 {
	@Accessor("cubes")
	List<ModelPart.Cube> betterArrows$cubes();

	@Accessor("children")
	Map<String, ModelPart> betterArrows$children();
	//? } else {
	/*@Accessor("cubes")
	ObjectList<ModelPart.Cube> betterArrows$cubes();

	@Accessor("children")
	ObjectList<ModelPart> betterArrows$children();
	*///? }
}
