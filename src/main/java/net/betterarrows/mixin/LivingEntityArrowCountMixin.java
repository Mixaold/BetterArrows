package net.betterarrows.mixin;

import net.betterarrows.BetterArrowsMod;
import net.betterarrows.StuckArrowRecord;
import net.betterarrows.StuckArrowStorage;
import net.betterarrows.StuckArrowStorageAccess;
import net.betterarrows.compat.Compat;
//? if !(fabric && >=1.21) && >=1.21.6 {
/*import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
*///? } else if !(fabric && >=1.21) {
/*import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.phys.Vec3;
*///? }
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Keeps the persisted stuck-arrow backlog in step with vanilla's arrow count decay, and persists
 * records directly on {@code LivingEntity} for loaders/versions without Fabric's 1.21+ attachments.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityArrowCountMixin implements StuckArrowStorageAccess {
	@Unique
	private static final String BETTER_ARROWS$NBT_KEY = "BetterArrowsStuck";

	@Unique
	private List<StuckArrowRecord> betterArrows$serverRecords = Collections.emptyList();

	@Override
	public List<StuckArrowRecord> betterArrows$getServerRecords() {
		return this.betterArrows$serverRecords == null ? Collections.emptyList() : this.betterArrows$serverRecords;
	}

	@Override
	public void betterArrows$setServerRecords(List<StuckArrowRecord> records) {
		this.betterArrows$serverRecords = records == null ? Collections.emptyList() : records;
	}

	@Inject(method = "setArrowCount", at = @At("HEAD"))
	private void betterArrows$trimStuckArrows(int count, CallbackInfo ci) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (Compat.isClientSide(Compat.level(self))) {
			return;
		}
		try {
			StuckArrowStorage.trimToCount(self, count);
		} catch (Exception e) {
			BetterArrowsMod.logOnce("Failed to trim the stuck-arrow backlog", e);
		}
	}

	//? if !(fabric && >=1.21) && >=1.21.6 {
	/*@Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
	private void betterArrows$saveStuckArrows(ValueOutput output, CallbackInfo ci) {
		List<StuckArrowRecord> records = this.betterArrows$serverRecords;
		if (records != null && !records.isEmpty()) {
			output.store(BETTER_ARROWS$NBT_KEY, StuckArrowRecord.CODEC.listOf(), records);
		}
	}

	@Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
	private void betterArrows$loadStuckArrows(ValueInput input, CallbackInfo ci) {
		this.betterArrows$serverRecords = input.read(BETTER_ARROWS$NBT_KEY, StuckArrowRecord.CODEC.listOf())
				.map(list -> {
					int keepFrom = Math.max(0, list.size() - BetterArrowsMod.MAX_STUCK_ARROWS);
					return Collections.unmodifiableList(new ArrayList<>(list.subList(keepFrom, list.size())));
				})
				.orElse(Collections.emptyList());
	}
	*///? } else if !(fabric && >=1.21) && >=1.21.5 {
	/*@Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
	private void betterArrows$saveStuckArrows(CompoundTag tag, CallbackInfo ci) {
		List<StuckArrowRecord> records = this.betterArrows$serverRecords;
		if (records == null || records.isEmpty()) {
			return;
		}
		ListTag list = new ListTag();
		for (StuckArrowRecord r : records) {
			CompoundTag entry = new CompoundTag();
			entry.putLong("id", r.hitId());
			entry.putDouble("ox", r.hitOffset().x);
			entry.putDouble("oy", r.hitOffset().y);
			entry.putDouble("oz", r.hitOffset().z);
			entry.putDouble("dx", r.direction().x);
			entry.putDouble("dy", r.direction().y);
			entry.putDouble("dz", r.direction().z);
			entry.putFloat("yaw", r.hitBodyYaw());
			list.add(entry);
		}
		tag.put(BETTER_ARROWS$NBT_KEY, list);
	}

	@Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
	private void betterArrows$loadStuckArrows(CompoundTag tag, CallbackInfo ci) {
		ListTag list = tag.getListOrEmpty(BETTER_ARROWS$NBT_KEY);
		if (list.isEmpty()) {
			this.betterArrows$serverRecords = Collections.emptyList();
			return;
		}
		int start = Math.max(0, list.size() - BetterArrowsMod.MAX_STUCK_ARROWS);
		List<StuckArrowRecord> loaded = new ArrayList<>(list.size() - start);
		for (int i = start; i < list.size(); i++) {
			CompoundTag e = list.getCompoundOrEmpty(i);
			loaded.add(new StuckArrowRecord(
					e.getLongOr("id", 0L),
					new Vec3(e.getDoubleOr("ox", 0.0), e.getDoubleOr("oy", 0.0), e.getDoubleOr("oz", 0.0)),
					new Vec3(e.getDoubleOr("dx", 1.0), e.getDoubleOr("dy", 0.0), e.getDoubleOr("dz", 0.0)),
					e.getFloatOr("yaw", 0.0F)));
		}
		this.betterArrows$serverRecords = Collections.unmodifiableList(loaded);
	}
	*///? } else if !(fabric && >=1.21) {
	/*@Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
	private void betterArrows$saveStuckArrows(CompoundTag tag, CallbackInfo ci) {
		List<StuckArrowRecord> records = this.betterArrows$serverRecords;
		if (records == null || records.isEmpty()) {
			return;
		}
		ListTag list = new ListTag();
		for (StuckArrowRecord r : records) {
			CompoundTag entry = new CompoundTag();
			entry.putLong("id", r.hitId());
			entry.putDouble("ox", r.hitOffset().x);
			entry.putDouble("oy", r.hitOffset().y);
			entry.putDouble("oz", r.hitOffset().z);
			entry.putDouble("dx", r.direction().x);
			entry.putDouble("dy", r.direction().y);
			entry.putDouble("dz", r.direction().z);
			entry.putFloat("yaw", r.hitBodyYaw());
			list.add(entry);
		}
		tag.put(BETTER_ARROWS$NBT_KEY, list);
	}

	@Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
	private void betterArrows$loadStuckArrows(CompoundTag tag, CallbackInfo ci) {
		if (!tag.contains(BETTER_ARROWS$NBT_KEY, 9)) {
			this.betterArrows$serverRecords = Collections.emptyList();
			return;
		}
		ListTag list = tag.getList(BETTER_ARROWS$NBT_KEY, 10);
		int start = Math.max(0, list.size() - BetterArrowsMod.MAX_STUCK_ARROWS);
		List<StuckArrowRecord> loaded = new ArrayList<>(list.size() - start);
		for (int i = start; i < list.size(); i++) {
			CompoundTag e = list.getCompound(i);
			loaded.add(new StuckArrowRecord(
					e.getLong("id"),
					new Vec3(e.getDouble("ox"), e.getDouble("oy"), e.getDouble("oz")),
					new Vec3(e.getDouble("dx"), e.getDouble("dy"), e.getDouble("dz")),
					e.getFloat("yaw")));
		}
		this.betterArrows$serverRecords = Collections.unmodifiableList(loaded);
	}
	*///? }
}
