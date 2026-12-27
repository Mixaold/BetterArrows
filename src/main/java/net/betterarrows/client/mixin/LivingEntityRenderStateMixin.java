package net.betterarrows.client.mixin;

import net.betterarrows.client.StuckArrowClientCache;
import net.betterarrows.client.state.StuckArrowsAccess;
//? if >=1.21.3 {
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
//? } else {
/*import net.minecraft.world.entity.LivingEntity;
*///? }
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import java.util.Collections;
import java.util.List;

//? if >=1.21.3 {
@Mixin(LivingEntityRenderState.class)
//? } else {
/*@Mixin(LivingEntity.class)
*///? }
public abstract class LivingEntityRenderStateMixin implements StuckArrowsAccess {
	@Unique
	private List<StuckArrowClientCache.Entry> betterArrows$stuckArrows = Collections.emptyList();

	@Unique
	private long betterArrows$renderPass;

	@Override
	public List<StuckArrowClientCache.Entry> betterArrows$getStuckArrows() {
		return this.betterArrows$stuckArrows == null ? Collections.emptyList() : this.betterArrows$stuckArrows;
	}

	@Override
	public void betterArrows$setStuckArrows(List<StuckArrowClientCache.Entry> arrows) {
		this.betterArrows$stuckArrows = arrows;
	}

	@Override
	public long betterArrows$getRenderPass() {
		return this.betterArrows$renderPass;
	}

	@Override
	public void betterArrows$setRenderPass(long pass) {
		this.betterArrows$renderPass = pass;
	}
}
