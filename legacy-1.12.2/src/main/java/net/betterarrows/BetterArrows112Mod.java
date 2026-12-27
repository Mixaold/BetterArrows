package net.betterarrows;

import net.betterarrows.client.BetterArrows112Client;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ThreadLocalRandom;

@Mod(modid = BetterArrows112Mod.MOD_ID, name = "Better Arrows", version = "1.2.0", acceptableRemoteVersions = "*")
public class BetterArrows112Mod {
	public static final String MOD_ID = "betterarrows";
	public static final Logger LOGGER = LogManager.getLogger(MOD_ID);
	public static final int MAX_STUCK_ARROWS = 32;
	private static final String NBT_KEY = "BetterArrowsStuck";
	private static final double ANCHOR_PULLBACK = 0.2;
	private static final double BOUNCE_CLEARANCE = 0.05;

	public static final SimpleNetworkWrapper NETWORK = NetworkRegistry.INSTANCE.newSimpleChannel(MOD_ID);

	private static final Map<SoundType, float[]> BOUNCE_TABLE = buildBounceTable();
	private static final float[] DEFAULT_BOUNCE = { 0.5F, 0.5F };

	private static final Map<EntityArrow, ArrowState> ARROW_STATES = new WeakHashMap<>();
	private static final List<PendingHit> PENDING_HITS = new ArrayList<>();

	private static final class ArrowState {
		int bounces;
		int slides;
		int lastSlideTick = Integer.MIN_VALUE;
	}

	private static final class PendingHit {
		final EntityLivingBase target;
		final int countBefore;
		final Vec3d hitOffset;
		final Vec3d direction;
		final float bodyYaw;

		PendingHit(EntityLivingBase target, int countBefore, Vec3d hitOffset, Vec3d direction, float bodyYaw) {
			this.target = target;
			this.countBefore = countBefore;
			this.hitOffset = hitOffset;
			this.direction = direction;
			this.bodyYaw = bodyYaw;
		}
	}

	private static Map<SoundType, float[]> buildBounceTable() {
		Map<SoundType, float[]> m = new IdentityHashMap<>();
		putGroup(m, 1.0F, 1.0F, SoundType.STONE, SoundType.METAL, SoundType.GLASS, SoundType.ANVIL);
		putGroup(m, 0.55F, 0.55F, SoundType.WOOD, SoundType.LADDER);
		putGroup(m, 0.25F, 0.80F, SoundType.SAND, SoundType.GROUND, SoundType.PLANT);
		putGroup(m, 0.0F, 0.0F, SoundType.SNOW, SoundType.CLOTH, SoundType.SLIME);
		return m;
	}

	private static void putGroup(Map<SoundType, float[]> m, float angle, float energy, SoundType... types) {
		float[] pair = { angle, energy };
		for (SoundType t : types) m.put(t, pair);
	}

	@Mod.EventHandler
	public void preInit(FMLPreInitializationEvent event) {
		NETWORK.registerMessage(ArrowStuckPacket112.Handler.class, ArrowStuckPacket112.class, 0, Side.CLIENT);
		MinecraftForge.EVENT_BUS.register(this);
	}

	@Mod.EventHandler
	public void init(FMLInitializationEvent event) {
		if (FMLCommonHandler.instance().getSide() == Side.CLIENT) {
			BetterArrows112Client.init();
		}
	}

	@Mod.EventHandler
	public void postInit(FMLPostInitializationEvent event) {
		if (FMLCommonHandler.instance().getSide() == Side.CLIENT) {
			BetterArrows112Client.postInit();
		}
		LOGGER.info("Better Arrows 1.12.2 initialized");
	}

	@SubscribeEvent
	public void onArrowImpact(ProjectileImpactEvent.Arrow event) {
		EntityArrow arrow = event.getArrow();
		RayTraceResult hit = event.getRayTraceResult();
		if (arrow == null || hit == null || arrow.world == null) return;

		if (hit.typeOfHit == RayTraceResult.Type.BLOCK && hit.getBlockPos() != null) {
			handleBlockImpact(event, arrow, hit);
		} else if (hit.typeOfHit == RayTraceResult.Type.ENTITY && !arrow.world.isRemote
				&& hit.entityHit instanceof EntityLivingBase) {
			handleEntityImpact(arrow, (EntityLivingBase) hit.entityHit, hit);
		}
	}

	private void handleEntityImpact(EntityArrow arrow, EntityLivingBase target, RayTraceResult hit) {
		if (!BetterArrows112Config.stuckArrowsEnabled) return;
		Vec3d vel = new Vec3d(arrow.motionX, arrow.motionY, arrow.motionZ);
		double len = vel.length();
		if (!Double.isFinite(len) || len < 1.0E-4) return;
		Vec3d dir = vel.scale(1.0 / len);

		Vec3d arrowPos = new Vec3d(arrow.posX, arrow.posY, arrow.posZ);
		Vec3d start = arrowPos.subtract(vel);
		Vec3d end = arrowPos.add(vel.scale(2.0));
		AxisAlignedBB box = target.getEntityBoundingBox();
		RayTraceResult direct = box.calculateIntercept(start, end);
		if (direct == null) {
			direct = box.grow(0.3).calculateIntercept(start, end);
		}
		Vec3d hitLoc = direct != null ? direct.hitVec : arrowPos;
		Vec3d hitOffset = hitLoc.subtract(dir.scale(ANCHOR_PULLBACK))
				.subtract(target.posX, target.posY, target.posZ);
		if (!isFinite(hitOffset)) return;

		PENDING_HITS.add(new PendingHit(target, target.getArrowCountInEntity(), hitOffset, dir, target.renderYawOffset));
	}

	@SubscribeEvent
	public void onServerTick(TickEvent.ServerTickEvent event) {
		if (event.phase != TickEvent.Phase.END || PENDING_HITS.isEmpty()) return;
		Iterator<PendingHit> it = PENDING_HITS.iterator();
		while (it.hasNext()) {
			PendingHit p = it.next();
			it.remove();
			if (p.target == null || p.target.world == null || p.target.world.isRemote) continue;
			if (p.target.getArrowCountInEntity() > p.countBefore) {
				long hitId = ThreadLocalRandom.current().nextLong();
				persistRecord(p.target, hitId, p.hitOffset, p.direction, p.bodyYaw);
				ArrowStuckPacket112 pkt = new ArrowStuckPacket112(
						hitId, p.target.getEntityId(),
						p.hitOffset.x, p.hitOffset.y, p.hitOffset.z,
						p.direction.x, p.direction.y, p.direction.z,
						p.bodyYaw);
				NETWORK.sendToAllTracking(pkt, p.target);
				if (p.target instanceof EntityPlayerMP) {
					NETWORK.sendTo(pkt, (EntityPlayerMP) p.target);
				}
			}
		}
	}

	@SubscribeEvent
	public void onStartTracking(PlayerEvent.StartTracking event) {
		if (!(event.getEntityPlayer() instanceof EntityPlayerMP) || !(event.getTarget() instanceof EntityLivingBase)) {
			return;
		}
		EntityPlayerMP player = (EntityPlayerMP) event.getEntityPlayer();
		EntityLivingBase target = (EntityLivingBase) event.getTarget();
		NBTTagCompound data = target.getEntityData();
		if (!data.hasKey(NBT_KEY, 9)) return;
		NBTTagList list = data.getTagList(NBT_KEY, 10);
		if (list.tagCount() == 0) return;

		int arrowCount = target.getArrowCountInEntity();
		if (arrowCount < list.tagCount()) {
			target.setArrowCountInEntity(list.tagCount());
		}
		for (int i = 0; i < list.tagCount(); i++) {
			NBTTagCompound e = list.getCompoundTagAt(i);
			NETWORK.sendTo(new ArrowStuckPacket112(
					e.getLong("id"), target.getEntityId(),
					e.getDouble("ox"), e.getDouble("oy"), e.getDouble("oz"),
					e.getDouble("dx"), e.getDouble("dy"), e.getDouble("dz"),
					e.getFloat("yaw")), player);
		}
	}

	private static void persistRecord(EntityLivingBase target, long hitId, Vec3d offset, Vec3d dir, float bodyYaw) {
		NBTTagCompound data = target.getEntityData();
		NBTTagList existing = data.hasKey(NBT_KEY, 9) ? data.getTagList(NBT_KEY, 10) : new NBTTagList();
		NBTTagList updated = new NBTTagList();
		int start = Math.max(0, existing.tagCount() + 1 - MAX_STUCK_ARROWS);
		for (int i = start; i < existing.tagCount(); i++) {
			updated.appendTag(existing.getCompoundTagAt(i).copy());
		}
		NBTTagCompound entry = new NBTTagCompound();
		entry.setLong("id", hitId);
		entry.setDouble("ox", offset.x);
		entry.setDouble("oy", offset.y);
		entry.setDouble("oz", offset.z);
		entry.setDouble("dx", dir.x);
		entry.setDouble("dy", dir.y);
		entry.setDouble("dz", dir.z);
		entry.setFloat("yaw", bodyYaw);
		updated.appendTag(entry);
		data.setTag(NBT_KEY, updated);
	}

	private void handleBlockImpact(ProjectileImpactEvent.Arrow event, EntityArrow arrow, RayTraceResult hit) {
		World world = arrow.world;
		BlockPos pos = hit.getBlockPos();
		IBlockState state = world.getBlockState(pos);
		if (state.getMaterial() == Material.AIR) return;

		if (!world.isRemote) {
			if (trySlide(arrow, hit, state, pos)) {
				event.setCanceled(true);
				return;
			}
			if (!isIce(state) && tryRicochet(arrow, hit, state, pos)) {
				event.setCanceled(true);
				return;
			}
			// Normal landing: material sound & block debris particles.
			if (BetterArrows112Config.surfaceSoundsEnabled && state.getBlock() != Blocks.TNT) {
				SoundType st = state.getBlock().getSoundType(state, world, pos, arrow);
				world.playSound(null, arrow.posX, arrow.posY, arrow.posZ,
						st.getStepSound(), SoundCategory.NEUTRAL,
						BetterArrows112Config.surfaceSoundsVolume / 100.0F, 1.1F);
			}
			spawnBlockParticles((WorldServer) world, state, hit, 1.0F);
		}
	}

	private static boolean isIce(IBlockState state) {
		Block b = state.getBlock();
		return b == Blocks.ICE || b == Blocks.PACKED_ICE || b == Blocks.FROSTED_ICE;
	}

	private static boolean trySlide(EntityArrow arrow, RayTraceResult hit, IBlockState state, BlockPos pos) {
		if (!BetterArrows112Config.iceSlideEnabled || !isIce(state)) return false;
		ArrowState st = ARROW_STATES.computeIfAbsent(arrow, a -> new ArrowState());
		if (st.slides >= BetterArrows112Config.iceSlideMaxSlides) return false;

		Vec3d vel = new Vec3d(arrow.motionX, arrow.motionY, arrow.motionZ);
		double speed = vel.length();
		if (!Double.isFinite(speed) || speed <= 0.0) return false;

		EnumFacing face = hit.sideHit != null ? hit.sideHit : EnumFacing.UP;
		Vec3d normal = new Vec3d(face.getXOffset(), face.getYOffset(), face.getZOffset());
		double alongNormal = vel.dotProduct(normal);
		if (alongNormal >= 0.0) return false;

		double angle = Math.toDegrees(Math.asin(Math.min(-alongNormal / speed, 1.0)));
		double minSpeed = 0.15;
		if (angle > BetterArrows112Config.iceSlideMaxAngle || arrow.isInWater()) {
			if (speed < minSpeed) {
				if (face == EnumFacing.UP) return false;
				Vec3d loc = hit.hitVec != null ? hit.hitVec : new Vec3d(arrow.posX, arrow.posY, arrow.posZ);
				arrow.setPosition(loc.x + normal.x * BOUNCE_CLEARANCE,
						loc.y + normal.y * BOUNCE_CLEARANCE,
						loc.z + normal.z * BOUNCE_CLEARANCE);
				arrow.motionX = normal.x * 0.02;
				arrow.motionY = normal.y * 0.02 - 0.05;
				arrow.motionZ = normal.z * 0.02;
				arrow.velocityChanged = true;
				st.slides++;
				return true;
			}
			Vec3d loc = hit.hitVec != null ? hit.hitVec : new Vec3d(arrow.posX, arrow.posY, arrow.posZ);
			arrow.setPosition(loc.x + normal.x * BOUNCE_CLEARANCE,
					loc.y + normal.y * BOUNCE_CLEARANCE,
					loc.z + normal.z * BOUNCE_CLEARANCE);
			double kept = (BetterArrows112Config.iceSlideHardBounceKept / 100.0) * Math.cos(Math.toRadians(angle));
			Vec3d reflected = vel.subtract(normal.scale(2.0 * alongNormal)).scale(kept);
			arrow.motionX = reflected.x;
			arrow.motionY = reflected.y;
			arrow.motionZ = reflected.z;
			arrow.velocityChanged = true;
			st.slides++;
			playBounceEffects(arrow, state, pos, hit, (float) (speed / 3.0));
			return true;
		}

		int elapsed = Math.max(1, Math.min(5, arrow.ticksExisted - st.lastSlideTick));
		double speedKept = BetterArrows112Config.iceSlideSpeedKept / 100.0;
		double normalKept = BetterArrows112Config.iceSlideNormalKept / 100.0;
		Vec3d along = vel.subtract(normal.scale(alongNormal * (1.0 - normalKept))).scale(Math.pow(speedKept, elapsed));
		if (along.length() < minSpeed) return false;

		Vec3d loc = hit.hitVec != null ? hit.hitVec : new Vec3d(arrow.posX, arrow.posY, arrow.posZ);
		arrow.setPosition(loc.x + normal.x * BOUNCE_CLEARANCE,
				loc.y + normal.y * BOUNCE_CLEARANCE,
				loc.z + normal.z * BOUNCE_CLEARANCE);
		arrow.motionX = along.x;
		arrow.motionY = along.y;
		arrow.motionZ = along.z;
		arrow.velocityChanged = true;
		st.slides++;
		st.lastSlideTick = arrow.ticksExisted;
		if (-alongNormal > minSpeed) {
			playBounceEffects(arrow, state, pos, hit, (float) (speed / 3.0));
		}
		return true;
	}

	private static boolean tryRicochet(EntityArrow arrow, RayTraceResult hit, IBlockState state, BlockPos pos) {
		if (!BetterArrows112Config.ricochetEnabled) return false;
		ArrowState st = ARROW_STATES.computeIfAbsent(arrow, a -> new ArrowState());
		if (st.bounces >= BetterArrows112Config.ricochetMaxBounces) return false;

		Vec3d vel = new Vec3d(arrow.motionX, arrow.motionY, arrow.motionZ);
		double speed = vel.length();
		if (!(speed >= 0.6) || !Double.isFinite(speed)) return false;

		if (state.getMaterial() == Material.LEAVES) return false;
		SoundType soundType = state.getBlock().getSoundType(state, arrow.world, pos, arrow);
		float[] bounce = BOUNCE_TABLE.getOrDefault(soundType, DEFAULT_BOUNCE);
		if (bounce[0] <= 0.0F) return false;

		EnumFacing face = hit.sideHit != null ? hit.sideHit : EnumFacing.UP;
		Vec3d normal = new Vec3d(face.getXOffset(), face.getYOffset(), face.getZOffset());
		double alongNormal = vel.dotProduct(normal);
		if (alongNormal >= 0.0) return false;

		double angle = Math.toDegrees(Math.asin(Math.min(-alongNormal / speed, 1.0)));
		if (angle > BetterArrows112Config.ricochetMaxAngle * bounce[0]) return false;

		double kept = (BetterArrows112Config.ricochetEnergyRetained / 100.0) * bounce[1] * Math.cos(Math.toRadians(angle));
		Vec3d reflected = vel.subtract(normal.scale(2.0 * alongNormal)).scale(kept);
		Vec3d loc = hit.hitVec != null ? hit.hitVec : new Vec3d(arrow.posX, arrow.posY, arrow.posZ);
		arrow.setPosition(loc.x + normal.x * BOUNCE_CLEARANCE,
				loc.y + normal.y * BOUNCE_CLEARANCE,
				loc.z + normal.z * BOUNCE_CLEARANCE);
		arrow.motionX = reflected.x;
		arrow.motionY = reflected.y;
		arrow.motionZ = reflected.z;
		arrow.velocityChanged = true;
		st.bounces++;
		playBounceEffects(arrow, state, pos, hit, (float) (speed / 3.0));
		return true;
	}

	private static void playBounceEffects(EntityArrow arrow, IBlockState state, BlockPos pos, RayTraceResult hit, float intensity) {
		if (BetterArrows112Config.surfaceSoundsEnabled) {
			SoundType st = state.getBlock().getSoundType(state, arrow.world, pos, arrow);
			arrow.world.playSound(null, arrow.posX, arrow.posY, arrow.posZ,
					st.getStepSound(), SoundCategory.NEUTRAL,
					(BetterArrows112Config.surfaceSoundsVolume / 100.0F) * 0.8F, 1.5F);
		}
		if (arrow.world instanceof WorldServer) {
			spawnBlockParticles((WorldServer) arrow.world, state, hit, Math.min(intensity, 1.0F) * 0.5F);
		}
	}

	private static void spawnBlockParticles(WorldServer world, IBlockState state, RayTraceResult hit, float intensity) {
		if (!BetterArrows112Config.blockParticlesEnabled || state.getMaterial() == Material.AIR) return;
		int count = Math.round(BetterArrows112Config.blockParticlesCount * intensity);
		if (count <= 0) return;
		EnumFacing face = hit.sideHit != null ? hit.sideHit : EnumFacing.UP;
		Vec3d normal = new Vec3d(face.getXOffset(), face.getYOffset(), face.getZOffset());
		Vec3d loc = hit.hitVec != null ? hit.hitVec : new Vec3d(hit.getBlockPos().getX() + 0.5, hit.getBlockPos().getY() + 0.5, hit.getBlockPos().getZ() + 0.5);
		Vec3d spawn = loc.add(normal.scale(0.1));
		world.spawnParticle(EnumParticleTypes.BLOCK_CRACK, spawn.x, spawn.y, spawn.z,
				count, normal.x * 0.1, normal.y * 0.1, normal.z * 0.1, 0.05,
				Block.getStateId(state));
	}

	private static boolean isFinite(Vec3d v) {
		return Double.isFinite(v.x) && Double.isFinite(v.y) && Double.isFinite(v.z);
	}
}
