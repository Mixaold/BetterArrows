package net.betterarrows.client;

import net.betterarrows.BetterArrowsMod;
import net.betterarrows.network.ArrowStuckPayload;
//? if fabric {
import net.betterarrows.network.ServerPresencePayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
//? } else if forge {
/*import net.betterarrows.network.BetterArrowsNetwork;
*///? } else if neoforge && >=1.21 {
/*import net.betterarrows.network.ServerPresencePayload;
*///? }
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Client-side-only cache of stuck-arrow hit points, keyed by target entity id.
 */
public final class StuckArrowClientCache {
	private static final int MAX_RESOLVE_ATTEMPTS = 120;
	private static final long TRIM_GRACE_NANOS = 2_000_000_000L;

	public static final class Entry {
		public final long hitId;
		public final Vec3 hitOffset;
		public final Vec3 hitDirection;
		public final float hitBodyYaw;
		public @Nullable String resolvedPartPath;
		public int resolvedCubeIndex = -1;
		public @Nullable Vec3 boneLocalOffset;
		public @Nullable Vec3 boneLocalDirection;
		public int resolveAttempts;
		public long lastRenderedPass = Long.MIN_VALUE;
		public final boolean clientPredicted;
		private final long arrivalNanos = System.nanoTime();

		private Entry(long hitId, Vec3 hitOffset, Vec3 hitDirection, float hitBodyYaw, boolean clientPredicted) {
			this.hitId = hitId;
			this.hitOffset = hitOffset;
			this.hitDirection = hitDirection;
			this.hitBodyYaw = hitBodyYaw;
			this.clientPredicted = clientPredicted;
		}

		public boolean isResolved() {
			return this.resolvedPartPath != null && this.boneLocalOffset != null && this.boneLocalDirection != null;
		}

		public boolean givenUp() {
			return this.resolveAttempts >= MAX_RESOLVE_ATTEMPTS;
		}
	}

	private static final class Target {
		final List<Entry> entries = new ArrayList<>();
		int highWaterArrowCount = -1;
	}

	private static final Map<Integer, Target> BY_TARGET = new HashMap<>();
	private static final AtomicLong CLIENT_PREDICTED_IDS = new AtomicLong(-1L);
	private static volatile boolean serverSyncedThisSession;

	private StuckArrowClientCache() {
	}

	public static boolean hasServerMod() {
		if (serverSyncedThisSession) {
			return true;
		}
		Minecraft client = Minecraft.getInstance();
		if (client.hasSingleplayerServer()) {
			return true;
		}
		if (client.getConnection() == null) {
			return false;
		}
		//? if fabric && >=1.21 {
		return ClientPlayNetworking.canSend(ServerPresencePayload.TYPE);
		//? } else if fabric {
		/*return ClientPlayNetworking.canSend(ServerPresencePayload.ID);
		*///? } else if forge {
		/*return BetterArrowsNetwork.CHANNEL.isRemotePresent(client.getConnection().getConnection());
		*///? } else if neoforge && >=1.21 {
		/*return client.getConnection().hasChannel(ServerPresencePayload.TYPE);
		*///? } else {
		/*return client.getConnection().isConnected(ArrowStuckPayload.ID);
		*///? }
	}

	public static void onArrowStuck(ArrowStuckPayload payload) {
		serverSyncedThisSession = true;
		Minecraft client = Minecraft.getInstance();
		if (client.level == null) {
			return;
		}
		if (!isFinite(payload.hitOffset()) || !isFinite(payload.hitDirection())
				|| !Float.isFinite(payload.hitBodyYaw())) {
			return;
		}
		Entity targetEntity = client.level.getEntity(payload.targetEntityId());
		if (!(targetEntity instanceof LivingEntity)) {
			return;
		}

		Target target = BY_TARGET.computeIfAbsent(payload.targetEntityId(), id -> new Target());
		for (Entry existing : target.entries) {
			if (existing.hitId == payload.hitId()) {
				return;
			}
		}
		long now = System.nanoTime();
		for (int i = target.entries.size() - 1; i >= 0; i--) {
			Entry existing = target.entries.get(i);
			if (existing.clientPredicted && (now - existing.arrivalNanos) < TRIM_GRACE_NANOS) {
				target.entries.remove(i);
				break;
			}
		}
		target.entries.add(new Entry(payload.hitId(), payload.hitOffset(), payload.hitDirection(), payload.hitBodyYaw(), false));
		trimOldest(target, BetterArrowsMod.MAX_STUCK_ARROWS);
	}

	public static void onClientPredictedArrowStuck(
			int targetEntityId, Vec3 hitOffset, Vec3 hitDirection, float hitBodyYaw) {
		Minecraft client = Minecraft.getInstance();
		if (client.level == null) {
			return;
		}
		if (!isFinite(hitOffset) || !isFinite(hitDirection) || !Float.isFinite(hitBodyYaw)) {
			return;
		}
		Entity targetEntity = client.level.getEntity(targetEntityId);
		if (!(targetEntity instanceof LivingEntity)) {
			return;
		}
		Target target = BY_TARGET.computeIfAbsent(targetEntityId, id -> new Target());
		long id = CLIENT_PREDICTED_IDS.getAndDecrement();
		target.entries.add(new Entry(id, hitOffset, hitDirection, hitBodyYaw, true));
		trimOldest(target, BetterArrowsMod.MAX_STUCK_ARROWS);
	}

	public static List<Entry> getForRender(int targetEntityId, int arrowCount) {
		Target target = BY_TARGET.get(targetEntityId);
		if (target == null) {
			return Collections.emptyList();
		}

		if (target.highWaterArrowCount >= 0 && arrowCount < target.highWaterArrowCount) {
			trimToArrowCount(target, arrowCount);
		}
		target.highWaterArrowCount = Math.max(target.highWaterArrowCount, arrowCount);
		trimOldest(target, BetterArrowsMod.MAX_STUCK_ARROWS);

		if (target.entries.isEmpty()) {
			BY_TARGET.remove(targetEntityId);
			return Collections.emptyList();
		}
		return target.entries;
	}

	public static void remove(int targetEntityId) {
		BY_TARGET.remove(targetEntityId);
	}

	public static void clear() {
		BY_TARGET.clear();
		serverSyncedThisSession = false;
	}

	static String describeForDiagnostics() {
		StringBuilder out = new StringBuilder("targets=").append(BY_TARGET.size());
		for (Integer id : new java.util.TreeSet<>(BY_TARGET.keySet())) {
			Target target = BY_TARGET.get(id);
			out.append(" | ").append(id).append(" hw=").append(target.highWaterArrowCount).append(" [");
			for (int i = 0; i < target.entries.size(); i++) {
				Entry entry = target.entries.get(i);
				if (i > 0) {
					out.append(", ");
				}
				if (entry.isResolved()) {
					out.append(entry.resolvedPartPath);
					if (entry.lastRenderedPass != Long.MIN_VALUE) {
						out.append('*');
					}
				} else {
					out.append(entry.givenUp() ? '!' : '?').append(entry.resolveAttempts);
				}
			}
			out.append(']');
		}
		return out.toString();
	}

	private static void trimToArrowCount(Target target, int arrowCount) {
		int excess = target.entries.size() - Math.max(arrowCount, 0);
		if (excess <= 0) {
			return;
		}
		long now = System.nanoTime();
		int i = 0;
		while (excess > 0 && i < target.entries.size()) {
			if (now - target.entries.get(i).arrivalNanos >= TRIM_GRACE_NANOS) {
				target.entries.remove(i);
				excess--;
			} else {
				i++;
			}
		}
	}

	private static void trimOldest(Target target, int keep) {
		int excess = target.entries.size() - Math.max(keep, 0);
		for (int i = 0; i < excess; i++) {
			target.entries.remove(0);
		}
	}

	private static boolean isFinite(Vec3 v) {
		return Double.isFinite(v.x) && Double.isFinite(v.y) && Double.isFinite(v.z);
	}
}
