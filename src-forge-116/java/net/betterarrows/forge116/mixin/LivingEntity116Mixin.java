package net.betterarrows.forge116.mixin;

import net.betterarrows.forge116.BetterArrowsForge116;
import net.betterarrows.forge116.client.StuckArrowClient116;
import net.minecraft.entity.LivingEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.util.math.vector.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Mixin(LivingEntity.class)
public abstract class LivingEntity116Mixin implements BetterArrowsForge116.StorageAccess, StuckArrowClient116.RenderAccess {
	@Unique private static final String BETTER_ARROWS$NBT_KEY = "BetterArrowsStuck";
	@Unique private List<BetterArrowsForge116.Record> betterArrows$serverRecords = Collections.emptyList();
	@Unique private List<StuckArrowClient116.Entry> betterArrows$clientArrows = Collections.emptyList();
	@Unique private long betterArrows$renderPass;

	@Override
	public List<BetterArrowsForge116.Record> betterArrows$getServerRecords() {
		return betterArrows$serverRecords == null ? Collections.emptyList() : betterArrows$serverRecords;
	}

	@Override
	public void betterArrows$setServerRecords(List<BetterArrowsForge116.Record> records) {
		this.betterArrows$serverRecords = records == null ? Collections.emptyList() : records;
	}

	@Override
	public List<StuckArrowClient116.Entry> betterArrows$getStuckArrows() {
		return betterArrows$clientArrows == null ? Collections.emptyList() : betterArrows$clientArrows;
	}

	@Override
	public void betterArrows$setStuckArrows(List<StuckArrowClient116.Entry> arrows) {
		this.betterArrows$clientArrows = arrows;
	}

	@Override
	public long betterArrows$getRenderPass() {
		return betterArrows$renderPass;
	}

	@Override
	public void betterArrows$setRenderPass(long pass) {
		this.betterArrows$renderPass = pass;
	}

	@Inject(method = "setArrowCount", at = @At("HEAD"))
	private void betterArrows$trim(int count, CallbackInfo ci) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (!self.level.isClientSide) {
			BetterArrowsForge116.trimRecords(self, count);
		}
	}

	@Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
	private void betterArrows$save(CompoundNBT tag, CallbackInfo ci) {
		if (betterArrows$serverRecords == null || betterArrows$serverRecords.isEmpty()) return;
		ListNBT list = new ListNBT();
		for (BetterArrowsForge116.Record r : betterArrows$serverRecords) {
			CompoundNBT e = new CompoundNBT();
			e.putLong("id", r.hitId);
			e.putDouble("ox", r.hitOffset.x);
			e.putDouble("oy", r.hitOffset.y);
			e.putDouble("oz", r.hitOffset.z);
			e.putDouble("dx", r.direction.x);
			e.putDouble("dy", r.direction.y);
			e.putDouble("dz", r.direction.z);
			e.putFloat("yaw", r.hitBodyYaw);
			list.add(e);
		}
		tag.put(BETTER_ARROWS$NBT_KEY, list);
	}

	@Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
	private void betterArrows$load(CompoundNBT tag, CallbackInfo ci) {
		if (!tag.contains(BETTER_ARROWS$NBT_KEY, 9)) {
			this.betterArrows$serverRecords = Collections.emptyList();
			return;
		}
		ListNBT list = tag.getList(BETTER_ARROWS$NBT_KEY, 10);
		int start = Math.max(0, list.size() - BetterArrowsForge116.MAX_STUCK_ARROWS);
		List<BetterArrowsForge116.Record> loaded = new ArrayList<>(list.size() - start);
		for (int i = start; i < list.size(); i++) {
			CompoundNBT e = list.getCompound(i);
			loaded.add(new BetterArrowsForge116.Record(
					e.getLong("id"),
					new Vector3d(e.getDouble("ox"), e.getDouble("oy"), e.getDouble("oz")),
					new Vector3d(e.getDouble("dx"), e.getDouble("dy"), e.getDouble("dz")),
					e.getFloat("yaw")));
		}
		this.betterArrows$serverRecords = Collections.unmodifiableList(loaded);
	}
}
