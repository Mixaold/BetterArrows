package net.betterarrows;

import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Persistent server-side stuck-arrow record storage per {@link LivingEntity}.
 *
 * <p>On Fabric 1.21+ this delegates to {@link BetterArrowsMod#STUCK_ARROWS} so existing worlds
 * keep their saved attachment data seamlessly. On Fabric &lt;1.21, Forge, and NeoForge it stores
 * records in a field persisted through {@code LivingEntity}'s own save/load hooks.
 */
public final class StuckArrowStorage {
	private StuckArrowStorage() {
	}

	public static List<StuckArrowRecord> get(LivingEntity entity) {
		//? if fabric && >=1.21 {
		return entity.getAttachedOrElse(BetterArrowsMod.STUCK_ARROWS, Collections.emptyList());
		//? } else {
		/*if (entity instanceof StuckArrowStorageAccess) {
			List<StuckArrowRecord> list = ((StuckArrowStorageAccess) entity).betterArrows$getServerRecords();
			return list == null ? Collections.emptyList() : list;
		}
		return Collections.emptyList();
		*///? }
	}

	public static void add(LivingEntity entity, StuckArrowRecord record) {
		List<StuckArrowRecord> existing = get(entity);
		int keepFrom = Math.max(0, existing.size() + 1 - BetterArrowsMod.MAX_STUCK_ARROWS);
		List<StuckArrowRecord> updated = new ArrayList<>(existing.subList(keepFrom, existing.size()));
		updated.add(record);
		set(entity, Collections.unmodifiableList(updated));
	}

	public static void trimToCount(LivingEntity entity, int count) {
		List<StuckArrowRecord> existing = get(entity);
		if (existing.isEmpty()) {
			return;
		}
		if (count <= 0) {
			remove(entity);
			return;
		}
		if (existing.size() > count) {
			List<StuckArrowRecord> trimmed = new ArrayList<>(
					existing.subList(existing.size() - count, existing.size()));
			set(entity, Collections.unmodifiableList(trimmed));
		}
	}

	public static void set(LivingEntity entity, List<StuckArrowRecord> records) {
		//? if fabric && >=1.21 {
		entity.setAttached(BetterArrowsMod.STUCK_ARROWS, records);
		//? } else {
		/*if (entity instanceof StuckArrowStorageAccess) {
			((StuckArrowStorageAccess) entity).betterArrows$setServerRecords(records);
		}
		*///? }
	}

	public static void remove(LivingEntity entity) {
		//? if fabric && >=1.21 {
		entity.removeAttached(BetterArrowsMod.STUCK_ARROWS);
		//? } else {
		/*if (entity instanceof StuckArrowStorageAccess) {
			((StuckArrowStorageAccess) entity).betterArrows$setServerRecords(Collections.emptyList());
		}
		*///? }
	}
}
