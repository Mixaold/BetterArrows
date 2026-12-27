package net.betterarrows.forge116.mixin;

import net.minecraft.client.renderer.entity.model.AgeableModel;
import net.minecraft.client.renderer.model.ModelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AgeableModel.class)
public interface AgeableModel116Accessor {
	@Invoker("headParts") Iterable<ModelRenderer> betterArrows$headParts();
	@Invoker("bodyParts") Iterable<ModelRenderer> betterArrows$bodyParts();
	@Accessor("scaleHead") boolean betterArrows$scaleHead();
	@Accessor("yHeadOffset") float betterArrows$yHeadOffset();
	@Accessor("zHeadOffset") float betterArrows$zHeadOffset();
	@Accessor("babyHeadScale") float betterArrows$babyHeadScale();
	@Accessor("babyBodyScale") float betterArrows$babyBodyScale();
	@Accessor("bodyYOffset") float betterArrows$bodyYOffset();
}
