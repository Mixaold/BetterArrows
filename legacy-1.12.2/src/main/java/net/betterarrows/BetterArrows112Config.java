package net.betterarrows;

import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigManager;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Config(modid = BetterArrows112Mod.MOD_ID, name = BetterArrows112Mod.MOD_ID)
@Mod.EventBusSubscriber(modid = BetterArrows112Mod.MOD_ID)
public final class BetterArrows112Config {
	@Config.Name("Arrows stick where they hit")
	public static boolean stuckArrowsEnabled = true;

	@Config.Name("Stick during invulnerability frames")
	public static boolean stickThroughInvulnerability = false;

	@Config.Name("Material impact sounds")
	public static boolean surfaceSoundsEnabled = true;

	@Config.Name("Impact volume (%)")
	@Config.RangeInt(min = 0, max = 100)
	public static int surfaceSoundsVolume = 50;

	@Config.Name("Block debris")
	public static boolean blockParticlesEnabled = true;

	@Config.Name("Debris amount")
	@Config.RangeInt(min = 0, max = 32)
	public static int blockParticlesCount = 6;

	@Config.Name("Ricochet")
	public static boolean ricochetEnabled = true;

	@Config.Name("Max glancing angle (deg)")
	@Config.RangeInt(min = 0, max = 89)
	public static int ricochetMaxAngle = 35;

	@Config.Name("Speed kept per bounce (%)")
	@Config.RangeInt(min = 5, max = 100)
	public static int ricochetEnergyRetained = 35;

	@Config.Name("Max bounces")
	@Config.RangeInt(min = 0, max = 16)
	public static int ricochetMaxBounces = 2;

	@Config.Name("Arrows slide on ice")
	public static boolean iceSlideEnabled = true;

	@Config.Name("Slide up to angle (deg)")
	@Config.RangeInt(min = 0, max = 89)
	public static int iceSlideMaxAngle = 40;

	@Config.Name("Speed kept per contact (%)")
	@Config.RangeInt(min = 10, max = 99)
	public static int iceSlideSpeedKept = 85;

	@Config.Name("Settle onto ice (%)")
	@Config.RangeInt(min = 0, max = 90)
	public static int iceSlideNormalKept = 25;

	@Config.Name("Most contacts per slide")
	@Config.RangeInt(min = 1, max = 200)
	public static int iceSlideMaxSlides = 40;

	@Config.Name("Speed kept bouncing off ice (%)")
	@Config.RangeInt(min = 5, max = 90)
	public static int iceSlideHardBounceKept = 30;

	@Config.Name("Write debug info to log")
	public static boolean debugLogging = false;

	@SubscribeEvent
	public static void onConfigChanged(ConfigChangedEvent.OnConfigChangedEvent event) {
		if (BetterArrows112Mod.MOD_ID.equals(event.getModID())) {
			ConfigManager.sync(BetterArrows112Mod.MOD_ID, Config.Type.INSTANCE);
		}
	}
}
