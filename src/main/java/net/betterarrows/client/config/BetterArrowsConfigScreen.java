package net.betterarrows.client.config;

import net.betterarrows.compat.Compat;
import net.minecraft.client.gui.screens.Screen;

/**
 * Config screen entry point: uses Cloth Config when installed and supported on the active loader,
 * and seamlessly falls back to {@link NativeConfigScreen} otherwise.
 */
public final class BetterArrowsConfigScreen {
	private BetterArrowsConfigScreen() {
	}

	public static Screen create(Screen parent) {
		//? if cloth_config {
		if (Compat.isClothConfigLoaded()) {
			return ClothConfigScreenFactory.create(parent);
		}
		//? }
		return new NativeConfigScreen(parent);
	}
}
