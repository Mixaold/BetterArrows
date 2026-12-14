package net.betterarrows.compat;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
//? if >=1.21.11 {
import net.minecraft.resources.Identifier;
//? } else {
/*import net.minecraft.resources.ResourceLocation;
*///? }

/**
 * Small version-compat shims so call sites elsewhere in the mod stay version-free. Pattern and
 * some entries (id/ResourceLocation) match Better Mob Particles' {@code Compat}, re-verified
 * against this mod's own mixin targets with {@code javap} - see {@code docs/port-notes.md}.
 */
public final class Compat {
	private Compat() {
	}

	/**
	 * Mojang renamed {@code net.minecraft.resources.ResourceLocation} to
	 * {@code net.minecraft.resources.Identifier} starting with the 1.21.11 node (verified via
	 * {@code javap} against every node's mapped {@code minecraft-common.jar}: 1.21.1-1.21.10 still
	 * have {@code ResourceLocation}, only 1.21.11 and 26.2 have {@code Identifier}); both expose an
	 * identical {@code fromNamespaceAndPath(String, String)} factory.
	 */
	//? if >=1.21.11 {
	public static Identifier id(String namespace, String path) {
		return Identifier.fromNamespaceAndPath(namespace, path);
	}
	//? } else {
	/*public static ResourceLocation id(String namespace, String path) {
		return ResourceLocation.fromNamespaceAndPath(namespace, path);
	}
	*///? }

	/**
	 * Raises the flag {@code AbstractArrowImpactMixin} sets after a ricochet or ice-slide bounce so
	 * the corrected flight is pushed to clients - the same signal vanilla's own
	 * {@code Projectile#deflect} raises.
	 *
	 * <p>It is one field under two names: {@code Entity#hasImpulse} up to the 1.21.10 node,
	 * {@code Entity#needsSync} from 1.21.11 on. Verified with {@code javap -c}: {@code Projectile#deflect}
	 * does {@code putfield hasImpulse} at offset 22 on 1.21.1 and 1.21.10 and {@code putfield needsSync}
	 * at the same offset on 1.21.11 and 26.2, and {@code ServerEntity#sendChanges} reads
	 * {@code hasImpulse} (1.21.1/1.21.10) or {@code needsSync} (1.21.11/26.2) at the same two sites and
	 * clears it at the same place. {@code hasImpulse} does not exist on 1.21.11/26.2 and
	 * {@code needsSync} does not exist before it.
	 *
	 * <p>NOT {@code hurtMarked}: that is a different flag (it exists on every node alongside the
	 * other one) which makes {@code sendChanges} send an extra unconditional motion packet, and it is
	 * not what vanilla's deflection raises.
	 */
	public static void markNeedsSync(Entity self) {
		//? if >=1.21.11 {
		self.needsSync = true;
		//? } else {
		/*self.hasImpulse = true;
		*///? }
	}

	/**
	 * Whether a living entity is actively blocking with something right now - used by
	 * {@code AbstractArrowMixin} to leave a genuinely shielded hit alone even when
	 * {@code stickThroughInvulnerability} is on. {@code LivingEntity#getItemBlockingWith()} (added
	 * with the 1.21.2 "block with any item" rework) does not exist on the 1.21.1 node - verified
	 * with {@code javap}: absent on 1.21.1's {@code LivingEntity}, present from 1.21.3 onward. The
	 * 1.21.1 node falls back to the older {@code LivingEntity#isBlocking()}, present on every node
	 * checked (it predates and coexists with the newer method).
	 */
	//? if >=1.21.3 {
	public static boolean isBlocking(LivingEntity target) {
		return target.getItemBlockingWith() != null;
	}
	//? } else {
	/*public static boolean isBlocking(LivingEntity target) {
		return target.isBlocking();
	}
	*///? }

	/**
	 * The S2C play-channel payload registry, under two different names depending on the Fabric API
	 * floor: every 1.21.x node in this project (Fabric API 0.102.0+1.21 through 0.141.6+1.21.11)
	 * calls it {@code PayloadTypeRegistry.playS2C()}; only 26.2's floor (0.158.0+26.2) has the
	 * newer, Mojang-style {@code clientboundPlay()} name. Verified by extracting
	 * {@code fabric-networking-api-v1} from {@code META-INF/jars/} of every node's Fabric API
	 * coordinate and running {@code javap -p} against each: {@code playS2C()}/{@code playC2S()} on
	 * every 1.21.x floor (module versions 0.102.0 through 5.1.6+6b6d71a53e), only 26.2's module
	 * (6.3.3+72073ef09e) has {@code clientboundPlay()}/{@code serverboundPlay()} - unlike the
	 * ResourceLocation/Identifier rename, this boundary sits at 26.2 alone, not at 1.21.11.
	 */
	//? if >=26.1 {
	public static PayloadTypeRegistry<RegistryFriendlyByteBuf> playS2C() {
		return PayloadTypeRegistry.clientboundPlay();
	}

	public static PayloadTypeRegistry<RegistryFriendlyByteBuf> playC2S() {
		return PayloadTypeRegistry.serverboundPlay();
	}
	//? } else {
	/*public static PayloadTypeRegistry<RegistryFriendlyByteBuf> playS2C() {
		return PayloadTypeRegistry.playS2C();
	}

	public static PayloadTypeRegistry<RegistryFriendlyByteBuf> playC2S() {
		return PayloadTypeRegistry.playC2S();
	}
	*///? }

	/**
	 * A direction's unit vector as a (double-precision) {@code Vec3}. {@code Direction#getUnitVec3()}
	 * does not exist on the 1.21.1 node - verified with {@code javap}: 1.21.1's {@code Direction}
	 * exposes only the integer {@code getNormal()}/{@code getStepX/Y/Z()}; {@code getUnitVec3()} is
	 * present from 1.21.3 onward and on 26.2. The 1.21.1 node builds the same vector by hand from
	 * the step components.
	 */
	//? if >=1.21.3 {
	public static Vec3 unitVec3(Direction direction) {
		return direction.getUnitVec3();
	}
	//? } else {
	/*public static Vec3 unitVec3(Direction direction) {
		return new Vec3(direction.getStepX(), direction.getStepY(), direction.getStepZ());
	}
	*///? }

	/**
	 * A fixed-width 8-byte {@code long} stream codec. {@code ByteBufCodecs.LONG} does not exist on
	 * the 1.21.1 node - verified with {@code javap}: 1.21.1 only has the variable-width
	 * {@code VAR_LONG}; the fixed-width {@code LONG} is present from 1.21.3 onward and on 26.2. Wire
	 * format only has to agree with itself on one node (client and server always run the same
	 * jar), so falling back to {@code VAR_LONG} on 1.21.1 is safe.
	 */
	//? if >=1.21.3 {
	public static final StreamCodec<io.netty.buffer.ByteBuf, Long> LONG = ByteBufCodecs.LONG;
	//? } else {
	/*public static final StreamCodec<io.netty.buffer.ByteBuf, Long> LONG = ByteBufCodecs.VAR_LONG;
	*///? }

	/**
	 * Reads {@code Entity#invulnerableTime}. Mojang made the field private and exposed
	 * {@code Entity#getInvulnerableTime()} starting in 26.3 (verified via {@code javap}).
	 */
	//? if >=26.3 {
	/*public static int invulnerableTime(LivingEntity target) {
		return target.getInvulnerableTime();
	}
	*///? } else {
	public static int invulnerableTime(LivingEntity target) {
		return target.invulnerableTime;
	}
	//? }
}
