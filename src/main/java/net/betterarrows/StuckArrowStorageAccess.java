package net.betterarrows;

import java.util.List;

/**
 * Duck interface mixed into {@code LivingEntity} on versions/loaders that persist stuck arrows
 * directly inside entity NBT rather than via Fabric's 1.21+ Attachment API.
 */
public interface StuckArrowStorageAccess {
	List<StuckArrowRecord> betterArrows$getServerRecords();

	void betterArrows$setServerRecords(List<StuckArrowRecord> records);
}
