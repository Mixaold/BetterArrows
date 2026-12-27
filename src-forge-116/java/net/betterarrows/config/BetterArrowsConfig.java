package net.betterarrows.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.betterarrows.forge116.BetterArrowsForge116;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class BetterArrowsConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final String FILE_NAME = BetterArrowsForge116.MOD_ID + ".json";
	private static BetterArrowsConfig instance = new BetterArrowsConfig();

	public StuckArrows stuckArrows = new StuckArrows();
	public SurfaceSounds surfaceSounds = new SurfaceSounds();
	public ImpactParticles impactParticles = new ImpactParticles();
	public Ricochet ricochet = new Ricochet();
	public IceSlide iceSlide = new IceSlide();
	public StickThroughInvulnerability stickThroughInvulnerability = new StickThroughInvulnerability();
	public boolean debugLogging = false;

	public static BetterArrowsConfig get() {
		return instance;
	}

	public static void resetDefaults() {
		instance = new BetterArrowsConfig();
	}

	public static final class StuckArrows {
		public boolean enabled = true;
	}

	public static final class SurfaceSounds {
		public boolean enabled = true;
		public float volume = 0.5F;
	}

	public static final class ImpactParticles {
		public Block block = new Block();

		public static final class Block {
			public boolean enabled = true;
			public int count = 6;
		}
	}

	public static final class IceSlide {
		public boolean enabled = true;
		public float maxAngleDegrees = 40.0F;
		public float speedKept = 0.85F;
		public float normalKept = 0.25F;
		public int maxSlides = 40;
		public float hardBounceKept = 0.30F;
		public double minSpeed = 0.15;
	}

	public static final class Ricochet {
		public boolean enabled = true;
		public float maxGlancingAngleDegrees = 35.0F;
		public float energyRetained = 0.35F;
		public int maxBounces = 2;
		public double minSpeed = 0.6;
	}

	public static final class StickThroughInvulnerability {
		public boolean enabled = false;
	}

	public static void load() {
		Path path = FMLPaths.CONFIGDIR.get().resolve(FILE_NAME);
		try {
			if (Files.exists(path)) {
				try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
					BetterArrowsConfig loaded = GSON.fromJson(reader, BetterArrowsConfig.class);
					if (loaded != null) {
						loaded.fillMissingSections();
						loaded.clampToUsableRanges();
						instance = loaded;
					}
				}
			}
			save(path);
		} catch (Exception e) {
			BetterArrowsForge116.logOnce("Failed to load " + FILE_NAME + ", using defaults", e);
		}
	}

	public static void save() {
		try {
			save(FMLPaths.CONFIGDIR.get().resolve(FILE_NAME));
		} catch (Exception e) {
			BetterArrowsForge116.logOnce("Failed to save " + FILE_NAME, e);
		}
	}

	private static void save(Path path) throws IOException {
		Files.createDirectories(path.getParent());
		try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
			GSON.toJson(instance, writer);
		}
	}

	private void fillMissingSections() {
		if (this.stuckArrows == null) this.stuckArrows = new StuckArrows();
		if (this.surfaceSounds == null) this.surfaceSounds = new SurfaceSounds();
		if (this.impactParticles == null) this.impactParticles = new ImpactParticles();
		if (this.impactParticles.block == null) this.impactParticles.block = new ImpactParticles.Block();
		if (this.ricochet == null) this.ricochet = new Ricochet();
		if (this.iceSlide == null) this.iceSlide = new IceSlide();
		if (this.stickThroughInvulnerability == null) this.stickThroughInvulnerability = new StickThroughInvulnerability();
	}

	private void clampToUsableRanges() {
		this.surfaceSounds.volume = clamp(this.surfaceSounds.volume, 0.0F, 1.0F);
		this.impactParticles.block.count = clamp(this.impactParticles.block.count, 0, 64);
		this.ricochet.maxGlancingAngleDegrees = clamp(this.ricochet.maxGlancingAngleDegrees, 0.0F, 89.0F);
		this.ricochet.energyRetained = clamp(this.ricochet.energyRetained, 0.05F, 1.0F);
		this.ricochet.maxBounces = clamp(this.ricochet.maxBounces, 0, 16);
		this.ricochet.minSpeed = Math.max(this.ricochet.minSpeed, 0.0);
		this.iceSlide.maxAngleDegrees = clamp(this.iceSlide.maxAngleDegrees, 0.0F, 89.0F);
		this.iceSlide.speedKept = clamp(this.iceSlide.speedKept, 0.1F, 0.99F);
		this.iceSlide.normalKept = clamp(this.iceSlide.normalKept, 0.0F, 0.9F);
		this.iceSlide.hardBounceKept = clamp(this.iceSlide.hardBounceKept, 0.05F, 0.9F);
		this.iceSlide.maxSlides = clamp(this.iceSlide.maxSlides, 1, 200);
		this.iceSlide.minSpeed = Math.max(this.iceSlide.minSpeed, 0.01);
	}

	private static float clamp(float value, float min, float max) {
		if (!Float.isFinite(value)) return min;
		return value < min ? min : Math.min(value, max);
	}

	private static int clamp(int value, int min, int max) {
		return value < min ? min : Math.min(value, max);
	}
}
