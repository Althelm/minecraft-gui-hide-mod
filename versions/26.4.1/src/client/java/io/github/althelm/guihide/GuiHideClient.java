package io.github.althelm.guihide;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingContext;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;

import io.github.althelm.guihide.config.GuiHideConfig;
import io.github.althelm.guihide.config.HudElementSetting;
import io.github.althelm.guihide.screen.GuiHideScreen;

/**
 * GUI Hide: hides HUD elements on a key press while keeping the first-person
 * hands / held item visible.
 *
 * <p>How it works: in vanilla, first-person hand rendering happens in the
 * game renderer, completely separately from the HUD ({@code Gui}/{@code Hud}).
 * This mod uses Fabric's {@link HudElementRegistry#replaceElement} to wrap each
 * supported vanilla HUD element and simply skip drawing it while hidden mode is
 * on. The hand is never touched, so it always stays on screen. (Camera lock
 * is the one exception: a small mixin in MouseHandler, see the mixin package.)</p>
 */
public final class GuiHideClient implements ClientModInitializer {
	public static final String MOD_ID = "guihide";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(id("main"));

	private static KeyMapping toggleKey;
	private static KeyMapping settingsKey;
	private static KeyMapping cameraKey;

	/** Camera lock state (runtime only, deliberately not persisted). */
	private static boolean cameraLocked;

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	public static boolean isCameraLocked() {
		return cameraLocked;
	}

	@Override
	public void onInitializeClient() {
		GuiHideConfig.load();
		registerHudElements();

		// Default keys (rebindable in Options -> Controls -> GUI Hide):
		//   H - toggle hidden mode, O - open the settings screen,
		//   C - lock/unlock the camera rotation against mouse movement.
		toggleKey = KeyMappingHelper.registerKeyMapping(
			new KeyMapping("key.guihide.toggle", InputConstants.Type.KEYBOARD, InputConstants.KEY_H, CATEGORY),
			KeyMappingContext.IN_GAME);
		settingsKey = KeyMappingHelper.registerKeyMapping(
			new KeyMapping("key.guihide.settings", InputConstants.Type.KEYBOARD, InputConstants.KEY_O, CATEGORY),
			KeyMappingContext.IN_GAME);
		cameraKey = KeyMappingHelper.registerKeyMapping(
			new KeyMapping("key.guihide.camera_lock", InputConstants.Type.KEYBOARD, InputConstants.KEY_C, CATEGORY),
			KeyMappingContext.IN_GAME);

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (toggleKey.consumeClick()) {
				GuiHideConfig config = GuiHideConfig.get();
				config.toggleHidden();
				if (client.player != null) {
					client.player.sendSystemMessage(Component.translatable(
						config.hidden ? "message.guihide.hidden" : "message.guihide.shown"));
				}
			}

			while (cameraKey.consumeClick()) {
				cameraLocked = !cameraLocked;
				if (client.player != null) {
					client.player.sendSystemMessage(Component.translatable(
						cameraLocked ? "message.guihide.camera_locked" : "message.guihide.camera_unlocked"));
				}
			}

			while (settingsKey.consumeClick()) {
				client.gui.setScreen(new GuiHideScreen(client.gui.screen()));
			}
		});

		LOGGER.info("GUI Hide initialized (hidden mode: {})", GuiHideConfig.get().hidden);
	}

	/**
	 * Replaces every supported vanilla HUD element with a wrapper that only
	 * forwards the draw call while the element is not hidden in the config.
	 * The check happens at render time, so toggling takes effect instantly.
	 */
	private static void registerHudElements() {
		for (HudElementSetting setting : HudElementSetting.values()) {
			HudElementRegistry.replaceElement(setting.id(), vanilla -> new HudElement() {
				@Override
				public void extractRenderState(GuiGraphicsExtractor graphics) {
					if (!GuiHideConfig.get().isElementHidden(setting)) {
						vanilla.extractRenderState(graphics);
					}
				}

				@Override
				public void update(DeltaTracker deltaTracker) {
					// Always forward updates so vanilla timers (title fade-out,
					// chat message expiry, boss bar, ...) keep running while hidden.
					vanilla.update(deltaTracker);
				}
			});
		}
	}
}
