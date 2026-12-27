package net.betterarrows.client.config;

import net.betterarrows.compat.Compat;
import net.betterarrows.config.BetterArrowsConfig;
//? if <1.20.1 {
/*import com.mojang.blaze3d.vertex.PoseStack;
*///? }
//? if >=1.20.1 && <1.20.4 {
/*import net.minecraft.client.gui.GuiGraphics;
*///? }
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
//? if >=1.20.4 {
import net.minecraft.client.gui.components.StringWidget;
//? }
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.function.IntConsumer;

/**
 * Pure vanilla paged settings screen used whenever Cloth Config is absent (or unavailable on
 * Forge 1.21.5+). Covers every Better Arrows option across 3 tabs: Stuck Arrows, Impact, Ricochet.
 */
public final class NativeConfigScreen extends Screen {
	private final Screen parent;
	private final int page;

	public NativeConfigScreen(Screen parent) {
		this(parent, 0);
	}

	private NativeConfigScreen(Screen parent, int page) {
		super(Compat.translatable("betterarrows.config.title"));
		this.parent = parent;
		this.page = page;
	}

	@Override
	protected void init() {
		BetterArrowsConfig cfg = BetterArrowsConfig.get();
		int cx = this.width / 2;

		//? if >=1.20.4 {
		addWidgetSafe(new StringWidget(cx - 110, 10, 220, 14, this.title, this.font));
		//? }

		// Category tab buttons
		int tabW = 96;
		int tabY = 28;
		addWidgetSafe(makeTabButton(cx - tabW - 4 - tabW / 2, tabY, tabW, "category.arrows", 0));
		addWidgetSafe(makeTabButton(cx - tabW / 2, tabY, tabW, "category.impact", 1));
		addWidgetSafe(makeTabButton(cx + tabW / 2 + 4, tabY, tabW, "category.ricochet", 2));

		int y = 56;
		int step = 23;
		if (this.page == 0) {
			int w = 240;
			int x = cx - w / 2;
			addWidgetSafe(makeButton(x, y, w, 20, boolLabel("stuckArrows", cfg.stuckArrows.enabled), btn -> {
				cfg.stuckArrows.enabled = !cfg.stuckArrows.enabled;
				btn.setMessage(boolLabel("stuckArrows", cfg.stuckArrows.enabled));
			}));
			y += step;
			addWidgetSafe(makeButton(x, y, w, 20, boolLabel("stickThroughInvulnerability", cfg.stickThroughInvulnerability.enabled), btn -> {
				cfg.stickThroughInvulnerability.enabled = !cfg.stickThroughInvulnerability.enabled;
				btn.setMessage(boolLabel("stickThroughInvulnerability", cfg.stickThroughInvulnerability.enabled));
			}));
			y += step;
			addWidgetSafe(makeButton(x, y, w, 20, boolLabel("debugLogging", cfg.debugLogging), btn -> {
				cfg.debugLogging = !cfg.debugLogging;
				btn.setMessage(boolLabel("debugLogging", cfg.debugLogging));
			}));
		} else if (this.page == 1) {
			int w = 240;
			int x = cx - w / 2;
			addWidgetSafe(makeButton(x, y, w, 20, boolLabel("surfaceSounds", cfg.surfaceSounds.enabled), btn -> {
				cfg.surfaceSounds.enabled = !cfg.surfaceSounds.enabled;
				btn.setMessage(boolLabel("surfaceSounds", cfg.surfaceSounds.enabled));
			}));
			y += step;
			addWidgetSafe(new IntSlider(x, y, w, 20, "surfaceSoundsVolume", 0, 100,
					Math.round(cfg.surfaceSounds.volume * 100.0F), v -> cfg.surfaceSounds.volume = v / 100.0F));
			y += step;
			addWidgetSafe(makeButton(x, y, w, 20, boolLabel("blockParticles", cfg.impactParticles.block.enabled), btn -> {
				cfg.impactParticles.block.enabled = !cfg.impactParticles.block.enabled;
				btn.setMessage(boolLabel("blockParticles", cfg.impactParticles.block.enabled));
			}));
			y += step;
			addWidgetSafe(new IntSlider(x, y, w, 20, "blockParticlesCount", 0, 32,
					cfg.impactParticles.block.count, v -> cfg.impactParticles.block.count = v));
		} else {
			// Two-column compact layout for Ricochet (left) and Ice Slide (right)
			int colW = 154;
			int lx = cx - colW - 4;
			int rx = cx + 4;
			int ly = y;
			addWidgetSafe(makeButton(lx, ly, colW, 20, boolLabel("ricochet", cfg.ricochet.enabled), btn -> {
				cfg.ricochet.enabled = !cfg.ricochet.enabled;
				btn.setMessage(boolLabel("ricochet", cfg.ricochet.enabled));
			}));
			ly += step;
			addWidgetSafe(new IntSlider(lx, ly, colW, 20, "ricochetAngle", 0, 89,
					Math.round(cfg.ricochet.maxGlancingAngleDegrees), v -> cfg.ricochet.maxGlancingAngleDegrees = v));
			ly += step;
			addWidgetSafe(new IntSlider(lx, ly, colW, 20, "ricochetEnergy", 5, 100,
					Math.round(cfg.ricochet.energyRetained * 100.0F), v -> cfg.ricochet.energyRetained = v / 100.0F));
			ly += step;
			addWidgetSafe(new IntSlider(lx, ly, colW, 20, "ricochetMaxBounces", 0, 8,
					cfg.ricochet.maxBounces, v -> cfg.ricochet.maxBounces = v));

			int ry = y;
			addWidgetSafe(makeButton(rx, ry, colW, 20, boolLabel("iceSlide", cfg.iceSlide.enabled), btn -> {
				cfg.iceSlide.enabled = !cfg.iceSlide.enabled;
				btn.setMessage(boolLabel("iceSlide", cfg.iceSlide.enabled));
			}));
			ry += step;
			addWidgetSafe(new IntSlider(rx, ry, colW, 20, "iceSlideAngle", 0, 89,
					Math.round(cfg.iceSlide.maxAngleDegrees), v -> cfg.iceSlide.maxAngleDegrees = v));
			ry += step;
			addWidgetSafe(new IntSlider(rx, ry, colW, 20, "iceSlideKept", 10, 99,
					Math.round(cfg.iceSlide.speedKept * 100.0F), v -> cfg.iceSlide.speedKept = v / 100.0F));
			ry += step;
			addWidgetSafe(new IntSlider(rx, ry, colW, 20, "iceSlideSettle", 0, 90,
					Math.round(cfg.iceSlide.normalKept * 100.0F), v -> cfg.iceSlide.normalKept = v / 100.0F));
			ry += step;
			addWidgetSafe(new IntSlider(rx, ry, colW, 20, "iceSlideMax", 1, 200,
					cfg.iceSlide.maxSlides, v -> cfg.iceSlide.maxSlides = v));
			ry += step;
			addWidgetSafe(new IntSlider(rx, ry, colW, 20, "iceBounce", 5, 90,
					Math.round(cfg.iceSlide.hardBounceKept * 100.0F), v -> cfg.iceSlide.hardBounceKept = v / 100.0F));
		}

		int footerY = Math.max(204, this.height - 28);
		addWidgetSafe(makeButton(cx - 110, footerY, 105, 20, Compat.literal("Reset"), btn -> {
			BetterArrowsConfig.resetDefaults();
			setScreenSafe(new NativeConfigScreen(this.parent, this.page));
		}));
		addWidgetSafe(makeButton(cx + 5, footerY, 105, 20, CommonComponents.GUI_DONE, btn -> onClose()));
	}

	private Button makeTabButton(int x, int y, int w, String key, int targetPage) {
		String label = Compat.translatable("betterarrows.config." + key).getString();
		Component text = Compat.literal(targetPage == this.page ? "[" + label + "]" : label);
		Button btn = makeButton(x, y, w, 20, text, b -> setScreenSafe(new NativeConfigScreen(this.parent, targetPage)));
		btn.active = targetPage != this.page;
		return btn;
	}

	private void addWidgetSafe(AbstractWidget widget) {
		//? if >=1.18.2 {
		this.addRenderableWidget(widget);
		//? } else {
		/*this.addButton(widget);
		*///? }
	}

	private static Button makeButton(int x, int y, int w, int h, Component label, Button.OnPress onPress) {
		//? if >=1.20.1 {
		return Button.builder(label, onPress).bounds(x, y, w, h).build();
		//? } else {
		/*return new Button(x, y, w, h, label, onPress);
		*///? }
	}

	private static Component boolLabel(String key, boolean val) {
		String base = Compat.translatable("betterarrows.config." + key).getString();
		String onOff = (val ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF).getString();
		return Compat.literal(base + ": " + onOff);
	}

	private void setScreenSafe(Screen target) {
		if (this.minecraft == null) {
			return;
		}
		//? if >=26.3 {
		/*this.minecraft.gui.setScreen(target);
		*///? } else if >=26.1 {
		try {
			this.minecraft.setScreen(target);
		} catch (NoSuchMethodError err) {
			try {
				Object gui = this.minecraft.getClass().getField("gui").get(this.minecraft);
				gui.getClass().getMethod("setScreen", Screen.class).invoke(gui, target);
			} catch (Exception ignored) {
			}
		}
		//? } else {
		/*this.minecraft.setScreen(target);
		*///? }
	}

	@Override
	public void onClose() {
		BetterArrowsConfig.save();
		setScreenSafe(this.parent);
	}

	//? if >=1.20.1 && <1.20.4 {
	/*@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		this.renderBackground(graphics);
		graphics.drawCenteredString(this.font, this.title, this.width / 2, 12, 0xFFFFFF);
		super.render(graphics, mouseX, mouseY, partialTick);
	}
	*///? } else if <1.20.1 {
	/*@Override
	public void render(PoseStack poseStack, int mouseX, int mouseY, float partialTick) {
		this.renderBackground(poseStack);
		drawCenteredString(poseStack, this.font, this.title, this.width / 2, 12, 0xFFFFFF);
		super.render(poseStack, mouseX, mouseY, partialTick);
	}
	*///? }

	private static final class IntSlider extends AbstractSliderButton {
		private final String key;
		private final int min;
		private final int max;
		private final IntConsumer setter;

		IntSlider(int x, int y, int w, int h, String key, int min, int max, int initial, IntConsumer setter) {
			super(x, y, w, h, Compat.literal(""),
					(double) (Math.max(min, Math.min(max, initial)) - min) / (double) Math.max(1, max - min));
			this.key = key;
			this.min = min;
			this.max = max;
			this.setter = setter;
			updateMessage();
		}

		private int currentInt() {
			return (int) Math.round(this.min + this.value * (this.max - this.min));
		}

		@Override
		protected void updateMessage() {
			String base = Compat.translatable("betterarrows.config." + this.key).getString();
			this.setMessage(Compat.literal(base + ": " + currentInt()));
		}

		@Override
		protected void applyValue() {
			this.setter.accept(currentInt());
		}
	}
}
