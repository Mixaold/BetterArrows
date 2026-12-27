package net.betterarrows.forge116.mixin;

import net.minecraft.client.renderer.entity.model.TurtleModel;
import net.minecraft.client.renderer.model.ModelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(TurtleModel.class)
public interface TurtleModel116Accessor {
	@Accessor("eggBelly") ModelRenderer betterArrows$eggBelly();
}
