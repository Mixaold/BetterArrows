package net.betterarrows.forge116.mixin;

import net.minecraft.client.renderer.entity.model.LlamaModel;
import net.minecraft.client.renderer.model.ModelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LlamaModel.class)
public interface LlamaModel116Accessor {
	@Accessor("head") ModelRenderer betterArrows$head();
	@Accessor("body") ModelRenderer betterArrows$body();
	@Accessor("leg0") ModelRenderer betterArrows$leg0();
	@Accessor("leg1") ModelRenderer betterArrows$leg1();
	@Accessor("leg2") ModelRenderer betterArrows$leg2();
	@Accessor("leg3") ModelRenderer betterArrows$leg3();
	@Accessor("chest1") ModelRenderer betterArrows$chest1();
	@Accessor("chest2") ModelRenderer betterArrows$chest2();
}
