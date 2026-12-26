package io.github.althelm.guihide.screen;

import java.util.EnumMap;
import java.util.Map;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import io.github.althelm.guihide.config.GuiHideConfig;
import io.github.althelm.guihide.config.HudElementSetting;

/**
 * Settings screen for GUI Hide: one master switch plus a toggle per HUD
 * element. Element toggles decide which elements are hidden while hidden
 * mode is on, e.g. "hotbar: hidden, chat: shown" keeps the chat visible
 * even when everything else is hidden. The first-person hand is not
 * affected by any of these settings.
 */
public class GuiHideScreen extends Screen {
	private final Screen parent;
	private final Map<HudElementSetting, Button> elementButtons = new EnumMap<>(HudElementSetting.class);

	private Button masterButton;

	public GuiHideScreen(Screen parent) {
		super(Component.translatable("guihide.screen.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		this.elementButtons.clear();
		GuiHideConfig config = GuiHideConfig.get();

		// Master switch, centered under the title.
		int masterWidth = 240;
		this.masterButton = Button.builder(masterLabel(), button -> {
			config.toggleHidden();
			button.setMessage(masterLabel());
		}).bounds(this.width / 2 - masterWidth / 2, 40, masterWidth, 20).build();
		this.addRenderableWidget(this.masterButton);

		// Per-element toggles in a grid that adapts to the window size:
		// rows are filled first, then the grid grows sideways.
		HudElementSetting[] settings = HudElementSetting.values();
		int gridTop = 68;
		int gridBottom = this.height - 36;
		int availableHeight = Math.max(24, gridBottom - gridTop);
		int rowPitch = 24;
		int rows = Math.max(1, availableHeight / rowPitch);
		int cols = (settings.length + rows - 1) / rows;
		int gapX = 6;
		int buttonWidth = Math.max(60, Math.min(170, (this.width - 16 - (cols - 1) * gapX) / cols));
		int gridWidth = cols * buttonWidth + (cols - 1) * gapX;
		int startX = (this.width - gridWidth) / 2;

		for (int i = 0; i < settings.length; i++) {
			HudElementSetting setting = settings[i];
			int col = i / rows;
			int row = i % rows;
			int x = startX + col * (buttonWidth + gapX);
			int y = gridTop + row * rowPitch;

			Button button = Button.builder(elementLabel(setting), b -> {
				config.setElementMarkedHidden(setting, !config.isElementMarkedHidden(setting));
				b.setMessage(elementLabel(setting));
			}).bounds(x, y, buttonWidth, 20).build();

			this.elementButtons.put(setting, button);
			this.addRenderableWidget(button);
		}

		// Footer: Reset (left) and Done (center).
		int footerY = this.height - 30;
		Button resetButton = Button.builder(Component.translatable("guihide.screen.reset"), b -> {
			config.resetToDefaults();
			this.masterButton.setMessage(masterLabel());
			this.elementButtons.forEach((setting, button) -> button.setMessage(elementLabel(setting)));
		}).bounds(10, footerY, 100, 20).build();
		this.addRenderableWidget(resetButton);

		Button doneButton = Button.builder(Component.translatable("gui.done"), b -> this.onClose())
			.bounds(this.width / 2 - 100, footerY, 200, 20).build();
		this.addRenderableWidget(doneButton);
	}

	// Minecraft 26.3: Screen#extractRenderState still takes
	// (graphics, mouseX, mouseY, partialTick). The 26.4+ variant is in versions/26.4.1.
	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		super.extractRenderState(graphics, mouseX, mouseY, delta);
		drawCentered(graphics, this.title, 14);
		drawCentered(graphics, Component.translatable("guihide.screen.subtitle"), 26);
	}

	@Override
	public void onClose() {
		this.minecraft.gui.setScreen(this.parent);
	}

	private void drawCentered(GuiGraphicsExtractor graphics, Component text, int y) {
		graphics.text(this.font, text, this.width / 2 - this.font.width(text) / 2, y, 0xFFFFFFFF, true);
	}

	private static Component masterLabel() {
		return Component.translatable(
			GuiHideConfig.get().hidden ? "guihide.screen.master_hidden" : "guihide.screen.master_shown");
	}

	private static Component elementLabel(HudElementSetting setting) {
		boolean markedHidden = GuiHideConfig.get().isElementMarkedHidden(setting);
		return Component.translatable(setting.translationKey())
			.append(": ")
			.append(Component.translatable(markedHidden ? "guihide.state.hidden" : "guihide.state.shown"));
	}
}
