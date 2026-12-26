package io.github.althelm.guihide.config;

import net.minecraft.resources.Identifier;

import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;

/**
 * A vanilla HUD element that GUI Hide can suppress while hidden mode is on.
 * The order of the constants is the order used in the settings screen grid.
 *
 * <p>Note: the sleep overlay ({@code VanillaHudElements.SLEEP}) is intentionally
 * not listed — like vanilla F1, GUI Hide never hides it.</p>
 */
public enum HudElementSetting {
	HOTBAR(VanillaHudElements.HOTBAR, "hotbar"),
	CROSSHAIR(VanillaHudElements.CROSSHAIR, "crosshair"),
	HEALTH_BAR(VanillaHudElements.HEALTH_BAR, "health_bar"),
	FOOD_BAR(VanillaHudElements.FOOD_BAR, "food_bar"),
	ARMOR_BAR(VanillaHudElements.ARMOR_BAR, "armor_bar"),
	AIR_BAR(VanillaHudElements.AIR_BAR, "air_bar"),
	EXPERIENCE_LEVEL(VanillaHudElements.EXPERIENCE_LEVEL, "experience_level"),
	INFO_BAR(VanillaHudElements.INFO_BAR, "info_bar"),
	INFO_BAR_FOREGROUND(VanillaHudElements.INFO_BAR_FOREGROUND, "info_bar_foreground"),
	HELD_ITEM_TOOLTIP(VanillaHudElements.HELD_ITEM_TOOLTIP, "held_item_tooltip"),
	MOUNT_HEALTH(VanillaHudElements.MOUNT_HEALTH, "mount_health"),
	MOB_EFFECTS(VanillaHudElements.MOB_EFFECTS, "mob_effects"),
	BOSS_BAR(VanillaHudElements.BOSS_BAR, "boss_bar"),
	SCOREBOARD(VanillaHudElements.SCOREBOARD, "scoreboard"),
	CHAT(VanillaHudElements.CHAT, "chat"),
	PLAYER_LIST(VanillaHudElements.PLAYER_LIST, "player_list"),
	OVERLAY_MESSAGE(VanillaHudElements.OVERLAY_MESSAGE, "overlay_message"),
	TITLE_AND_SUBTITLE(VanillaHudElements.TITLE_AND_SUBTITLE, "title_and_subtitle"),
	SUBTITLES(VanillaHudElements.SUBTITLES, "subtitles"),
	DEMO_TIMER(VanillaHudElements.DEMO_TIMER, "demo_timer"),
	SPECTATOR_MENU(VanillaHudElements.SPECTATOR_MENU, "spectator_menu"),
	SPECTATOR_TOOLTIP(VanillaHudElements.SPECTATOR_TOOLTIP, "spectator_tooltip"),
	MISC_OVERLAYS(VanillaHudElements.MISC_OVERLAYS, "misc_overlays");

	private final Identifier id;
	private final String key;

	HudElementSetting(Identifier id, String key) {
		this.id = id;
		this.key = key;
	}

	/** The identifier of the vanilla HUD element in the Fabric HUD registry. */
	public Identifier id() {
		return this.id;
	}

	/** Stable config/file key, e.g. {@code "hotbar"}. */
	public String key() {
		return this.key;
	}

	/** Translation key for the element name shown in the settings screen. */
	public String translationKey() {
		return "guihide.element." + this.key;
	}
}
