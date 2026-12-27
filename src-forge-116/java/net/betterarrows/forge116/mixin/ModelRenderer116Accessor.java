package net.betterarrows.forge116.mixin;

import it.unimi.dsi.fastutil.objects.ObjectList;
import net.minecraft.client.renderer.model.ModelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ModelRenderer.class)
public interface ModelRenderer116Accessor {
	@Accessor("cubes")
	ObjectList<ModelRenderer.ModelBox> betterArrows$cubes();

	@Accessor("children")
	ObjectList<ModelRenderer> betterArrows$children();
}
