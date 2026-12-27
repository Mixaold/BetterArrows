package net.betterarrows.forge116.mixin;

import net.minecraft.client.renderer.entity.model.RabbitModel;
import net.minecraft.client.renderer.model.ModelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(RabbitModel.class)
public interface RabbitModel116Accessor {
	@Accessor("rearFootLeft") ModelRenderer betterArrows$rearFootLeft();
	@Accessor("rearFootRight") ModelRenderer betterArrows$rearFootRight();
	@Accessor("haunchLeft") ModelRenderer betterArrows$haunchLeft();
	@Accessor("haunchRight") ModelRenderer betterArrows$haunchRight();
	@Accessor("body") ModelRenderer betterArrows$body();
	@Accessor("frontLegLeft") ModelRenderer betterArrows$frontLegLeft();
	@Accessor("frontLegRight") ModelRenderer betterArrows$frontLegRight();
	@Accessor("head") ModelRenderer betterArrows$head();
	@Accessor("earRight") ModelRenderer betterArrows$earRight();
	@Accessor("earLeft") ModelRenderer betterArrows$earLeft();
	@Accessor("tail") ModelRenderer betterArrows$tail();
	@Accessor("nose") ModelRenderer betterArrows$nose();
}
