package io.github.althelm.guihide.config;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;

import net.fabricmc.loader.api.FabricLoader;

import io.github.althelm.guihide.GuiHideClient;

/**
 * GUI Hide configuration, stored as JSON in {@code config/guihide.json}.
 *
 * <p>Two levels of switches:</p>
 * <ul>
 *   <li>{@link #hidden} — the master switch toggled with the toggle keybind.
 *       When off, the whole HUD renders exactly like vanilla.</li>
 *   <li>{@link #elements} — per-element switches. When the master switch is on,
 *       only elements marked {@code true} here are actually hidden; unmarked
 *       elements stay visible. This lets you build presets such as
 *       "hide everything except the crosshair and chat".</li>
 * </ul>
 */
public final class GuiHideConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("guihide.json");

	private static GuiHideConfig instance = new GuiHideConfig();

	/** Master switch: hide the marked HUD elements while turned on. */
	public boolean hidden;

	/** Per-element switches by {@link HudElementSetting#key()}: {@code true} = hide when {@link #hidden} is on. */
	public Map<String, Boolean> elements = new LinkedHashMap<>();

	private GuiHideConfig() {
		this.elements = defaults();
	}

	public static GuiHideConfig get() {
		return instance;
	}

	public static void load() {
		if (!Files.exists(FILE)) {
			save();
			return;
		}

		try (Reader reader = Files.newBufferedReader(FILE)) {
			GuiHideConfig loaded = GSON.fromJson(reader, GuiHideConfig.class);
			if (loaded != null) {
				instance.hidden = loaded.hidden;
				if (loaded.elements != null) {
					// Start from defaults so new settings get sensible values,
					// then overlay whatever the file has. Unknown keys are dropped.
					Map<String, Boolean> merged = defaults();
					for (HudElementSetting setting : HudElementSetting.values()) {
						Boolean value = loaded.elements.get(setting.key());
						if (value != null) {
							merged.put(setting.key(), value);
						}
					}
					instance.elements = merged;
				}
			}
		} catch (IOException | JsonSyntaxException e) {
			GuiHideClient.LOGGER.warn("Failed to load config {}, using defaults", FILE, e);
		}
	}

	public static void save() {
		try (Writer writer = Files.newBufferedWriter(FILE)) {
			GSON.toJson(instance, writer);
		} catch (IOException e) {
			GuiHideClient.LOGGER.warn("Failed to save config {}", FILE, e);
		}
	}

	/** Whether the given element should not be drawn right now. */
	public boolean isElementHidden(HudElementSetting setting) {
		return this.hidden && isElementMarkedHidden(setting);
	}

	/** Whether the given element is marked for hiding in hidden mode. */
	public boolean isElementMarkedHidden(HudElementSetting setting) {
		return this.elements.getOrDefault(setting.key(), Boolean.TRUE);
	}

	public void toggleHidden() {
		this.hidden = !this.hidden;
		save();
	}

	public void setElementMarkedHidden(HudElementSetting setting, boolean markedHidden) {
		this.elements.put(setting.key(), markedHidden);
		save();
	}

	public void resetToDefaults() {
		this.hidden = false;
		this.elements = defaults();
		save();
	}

	private static Map<String, Boolean> defaults() {
		Map<String, Boolean> defaults = new LinkedHashMap<>();
		for (HudElementSetting setting : HudElementSetting.values()) {
			defaults.put(setting.key(), Boolean.TRUE);
		}
		return defaults;
	}
}
