package net.betterarrows.compat;

//? if fabric {
import net.fabricmc.loader.api.FabricLoader;
//? } else if forge {
/*import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLPaths;
*///? } else if neoforge {
/*import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
*///? }
//? if fabric && >=1.21 {
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
//? }
//? if (fabric || neoforge) && >=1.21 {
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
//? }
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
//? if <1.19.2 {
/*import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
*///? }
//? if >=1.21.11 {
import net.minecraft.resources.Identifier;
//? } else {
/*import net.minecraft.resources.ResourceLocation;
*///? }
//? if >=1.18.2 {
import net.minecraft.tags.TagKey;
//? } else {
/*import net.minecraft.tags.Tag;
*///? }
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Path;

/**
 * Multi-loader and cross-version shims so core mod logic stays clean across 1.16.5-26.4.1
 * on Fabric, Quilt, Forge, and NeoForge.
 */
public final class Compat {
	private Compat() {
	}

	//? if >=1.21.11 {
	public static Identifier id(String namespace, String path) {
		return Identifier.fromNamespaceAndPath(namespace, path);
	}
	//? } else if >=1.21 {
	/*public static ResourceLocation id(String namespace, String path) {
		return ResourceLocation.fromNamespaceAndPath(namespace, path);
	}
	*///? } else {
	/*public static ResourceLocation id(String namespace, String path) {
		return new ResourceLocation(namespace, path);
	}
	*///? }

	public static Path configDir() {
		//? if fabric {
		return FabricLoader.getInstance().getConfigDir();
		//? } else {
		/*return FMLPaths.CONFIGDIR.get();
		*///? }
	}

	public static boolean isClothConfigLoaded() {
		//? if fabric {
		return FabricLoader.getInstance().isModLoaded("cloth-config")
				|| FabricLoader.getInstance().isModLoaded("cloth-config2");
		//? } else if forge && >=26.1 {
		/*return ModList.isLoaded("cloth_config") || ModList.isLoaded("cloth-config");
		*///? } else if forge {
		/*return ModList.get().isLoaded("cloth_config") || ModList.get().isLoaded("cloth-config");
		*///? } else if neoforge {
		/*return ModList.get().isLoaded("cloth_config") || ModList.get().isLoaded("cloth-config");
		*///? }
	}

	public static Component translatable(String key) {
		//? if >=1.19.2 {
		return Component.translatable(key);
		//? } else {
		/*return new TranslatableComponent(key);
		*///? }
	}

	public static Component literal(String text) {
		//? if >=1.19.2 {
		return Component.literal(text);
		//? } else {
		/*return new TextComponent(text);
		*///? }
	}

	public static Level level(Entity entity) {
		//? if >=1.20.1 {
		return entity.level();
		//? } else {
		/*return entity.level;
		*///? }
	}

	public static boolean isClientSide(Level level) {
		//? if >=1.21.10 {
		return level.isClientSide();
		//? } else {
		/*return level.isClientSide;
		*///? }
	}

	//? if >=1.18.2 {
	public static boolean isBlock(BlockState state, TagKey<Block> tag) {
		return state.is(tag);
	}
	//? } else {
	/*public static boolean isBlock(BlockState state, Tag<Block> tag) {
		return state.is(tag);
	}
	*///? }

	public static void markNeedsSync(Entity self) {
		//? if >=1.21.11 {
		self.needsSync = true;
		//? } else {
		/*self.hasImpulse = true;
		*///? }
	}

	//? if >=1.21.3 {
	public static boolean isBlocking(LivingEntity target) {
		return target.getItemBlockingWith() != null;
	}
	//? } else {
	/*public static boolean isBlocking(LivingEntity target) {
		return target.isBlocking();
	}
	*///? }

	//? if >=1.21.3 {
	public static Vec3 unitVec3(Direction direction) {
		return direction.getUnitVec3();
	}
	//? } else {
	/*public static Vec3 unitVec3(Direction direction) {
		return new Vec3(direction.getStepX(), direction.getStepY(), direction.getStepZ());
	}
	*///? }

	//? if >=26.3 {
	/*public static int invulnerableTime(LivingEntity target) {
		return target.getInvulnerableTime();
	}
	*///? } else {
	public static int invulnerableTime(LivingEntity target) {
		return target.invulnerableTime;
	}
	//? }

	//? if fabric && >=26.1 {
	public static PayloadTypeRegistry<RegistryFriendlyByteBuf> playS2C() {
		return PayloadTypeRegistry.clientboundPlay();
	}

	public static PayloadTypeRegistry<RegistryFriendlyByteBuf> playC2S() {
		return PayloadTypeRegistry.serverboundPlay();
	}
	//? } else if fabric && >=1.21 {
	/*public static PayloadTypeRegistry<RegistryFriendlyByteBuf> playS2C() {
		return PayloadTypeRegistry.playS2C();
	}

	public static PayloadTypeRegistry<RegistryFriendlyByteBuf> playC2S() {
		return PayloadTypeRegistry.playC2S();
	}
	*///? }

	//? if (fabric || neoforge) && >=1.21.3 {
	public static final StreamCodec<io.netty.buffer.ByteBuf, Long> LONG = ByteBufCodecs.LONG;
	//? } else if (fabric || neoforge) && >=1.21 {
	/*public static final StreamCodec<io.netty.buffer.ByteBuf, Long> LONG = ByteBufCodecs.VAR_LONG;
	*///? }

	public static int clamp(int value, int min, int max) {
		return value < min ? min : (value > max ? max : value);
	}

	public static double clamp(double value, double min, double max) {
		return value < min ? min : (value > max ? max : value);
	}
}
