package io.github.althelm.guihide.screen;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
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
 *
 * <p>On wide enough windows a preview pane sits on the right: a magnified
 * schematic of the element under the mouse (or last clicked), anchored
 * near its real screen position on a mini-screen backdrop. Marked
 * elements are dimmed, and below the picture the element's name, current
 * mark and a short description are shown, so it is obvious which toggle
 * hides what. Button labels that would overflow are trimmed with an
 * ellipsis; the full name is always shown in the preview pane.</p>
 */
public class GuiHideScreen extends Screen {
	private static final int MARGIN = 8;
	private static final int GRID_TOP = 68;
	private static final int ROW_PITCH = 24;
	private static final int BUTTON_HEIGHT = 20;

	/** Reference size of the schematic game screen used by the preview. */
	private static final float REF_W = 320f;
	private static final float REF_H = 180f;

	private static final String[] HEART = {
		".XX.XX.",
		"XXXXXXX",
		"XXXXXXX",
		".XXXXX.",
		"..XXX..",
		"...X..."
	};

	private static final String[] ARMOR_ICON = {
		".XXXX.",
		"XXXXXX",
		"XXXXXX",
		"XXXXXX",
		".XXXX.",
		"..XX.."
	};

	private final Screen parent;
	private final Map<HudElementSetting, Button> elementButtons = new EnumMap<>(HudElementSetting.class);

	private Button masterButton;
	private HudElementSetting selected = HudElementSetting.HOTBAR;

	// Layout computed in init() (the screen re-initializes on resize).
	private boolean previewEnabled;
	private int buttonsAreaX;
	private int buttonsAreaWidth;
	private int elementButtonWidth;
	private int masterButtonWidth;
	private int paneX;
	private int paneY;
	private int paneWidth;
	private int paneHeight;

	public GuiHideScreen(Screen parent) {
		super(Component.translatable("guihide.screen.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		this.elementButtons.clear();
		GuiHideConfig config = GuiHideConfig.get();

		// The preview pane takes the right side; the buttons get what is left.
		// On narrow windows the pane is dropped and buttons span the full width.
		int desiredPaneWidth = Math.max(150, Math.min(210, this.width / 3));
		int fullAreaWidth = this.width - MARGIN * 2;
		this.previewEnabled = this.width >= 400 && fullAreaWidth - desiredPaneWidth - 16 >= 190;
		if (this.previewEnabled) {
			this.paneWidth = desiredPaneWidth;
			this.paneX = this.width - MARGIN - this.paneWidth;
		} else {
			this.paneWidth = 0;
			this.paneX = this.width;
		}
		this.buttonsAreaX = MARGIN;
		this.buttonsAreaWidth = this.previewEnabled
			? this.paneX - MARGIN - 8
			: fullAreaWidth;

		int gridBottom = this.height - 36;
		this.paneY = GRID_TOP;
		this.paneHeight = Math.max(0, gridBottom - GRID_TOP);

		// Master switch, centered above the buttons area.
		this.masterButtonWidth = Math.min(240, this.buttonsAreaWidth);
		this.masterButton = Button.builder(masterLabel(), button -> {
			config.toggleHidden();
			button.setMessage(masterLabel());
		}).bounds(
			this.buttonsAreaX + (this.buttonsAreaWidth - this.masterButtonWidth) / 2,
			40, this.masterButtonWidth, BUTTON_HEIGHT).build();
		this.addRenderableWidget(this.masterButton);

		// Per-element toggles in a grid that adapts to the window size:
		// rows are filled first, then the grid grows sideways.
		HudElementSetting[] settings = HudElementSetting.values();
		int availableHeight = Math.max(24, gridBottom - GRID_TOP);
		int rows = Math.max(1, availableHeight / ROW_PITCH);
		int cols = Math.max(1, (settings.length + rows - 1) / rows);
		int gapX = 6;
		this.elementButtonWidth = Math.max(70,
			Math.min(170, (this.buttonsAreaWidth - (cols - 1) * gapX) / cols));
		int gridWidth = cols * this.elementButtonWidth + (cols - 1) * gapX;
		int startX = this.buttonsAreaX + Math.max(0, (this.buttonsAreaWidth - gridWidth) / 2);

		for (int i = 0; i < settings.length; i++) {
			HudElementSetting setting = settings[i];
			int col = i / rows;
			int row = i % rows;
			int x = startX + col * (this.elementButtonWidth + gapX);
			int y = GRID_TOP + row * ROW_PITCH;

			Button button = Button.builder(elementLabel(setting), b -> {
				config.setElementMarkedHidden(setting, !config.isElementMarkedHidden(setting));
				b.setMessage(elementLabel(setting));
				this.selected = setting;
			}).bounds(x, y, this.elementButtonWidth, BUTTON_HEIGHT).build();

			this.elementButtons.put(setting, button);
			this.addRenderableWidget(button);
		}

		// Footer inside the buttons area: Reset (left) and Done (center).
		int footerY = this.height - 30;
		Button resetButton = Button.builder(Component.translatable("guihide.screen.reset"), b -> {
			config.resetToDefaults();
			this.masterButton.setMessage(masterLabel());
			this.elementButtons.forEach((setting, button) -> button.setMessage(elementLabel(setting)));
		}).bounds(this.buttonsAreaX, footerY, 100, BUTTON_HEIGHT).build();
		this.addRenderableWidget(resetButton);

		int doneWidth = Math.min(200, this.buttonsAreaWidth);
		Button doneButton = Button.builder(Component.translatable("gui.done"), b -> this.onClose())
			.bounds(
				this.buttonsAreaX + (this.buttonsAreaWidth - doneWidth) / 2,
				footerY, doneWidth, BUTTON_HEIGHT).build();
		this.addRenderableWidget(doneButton);
	}

	// Minecraft 26.3: Screen#extractRenderState still takes
	// (graphics, mouseX, mouseY, partialTick). The 26.4+ variant is in versions/26.4.1.
	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		super.extractRenderState(graphics, mouseX, mouseY, delta);

		// Hovering a toggle selects it in the preview pane.
		for (Map.Entry<HudElementSetting, Button> entry : this.elementButtons.entrySet()) {
			if (entry.getValue().isHovered()) {
				this.selected = entry.getKey();
			}
		}

		drawCentered(graphics, this.title, 14);
		drawCentered(graphics, Component.translatable("guihide.screen.subtitle"), 26);
		if (this.previewEnabled) {
			drawPreview(graphics);
		}
	}

	@Override
	public void onClose() {
		this.minecraft.gui.setScreen(this.parent);
	}

	// ------------------------------------------------------------------
	// Preview pane
	// ------------------------------------------------------------------

	private void drawPreview(GuiGraphicsExtractor graphics) {
		int x = this.paneX;
		int y = this.paneY;
		int w = this.paneWidth;
		int h = this.paneHeight;
		if (w <= 0 || h <= 0 || this.selected == null) {
			return;
		}
		GuiHideConfig config = GuiHideConfig.get();

		fillRect(graphics, x, y, x + w, y + h, 0xC0101010);
		drawBorder(graphics, x, y, w, h, 0xFF8A8A8A);

		int textW = w - 16;
		drawCenteredIn(graphics, Component.translatable("guihide.screen.preview"), x, w, y + 7, 0xFFFFFFFF);

		String description = Component.translatable(this.selected.translationKey() + ".desc").getString();
		List<String> descLines = wrap(description, textW);
		if (descLines.size() > 6) {
			descLines = new ArrayList<>(descLines.subList(0, 6));
		}

		// Stage box, then name / state / description below it. The whole
		// block is vertically centered in the pane instead of hugging the top.
		int boxW = textW;
		int boxH = Math.max(84, Math.min(boxW * 3 / 4, h - 150));
		int blockH = boxH + 8 + 10 + 2 + 12 + 4 + descLines.size() * 10;
		int availTop = y + 20;
		int availBottom = y + h - 16;
		int cursorY = availTop + Math.max(0, (availBottom - availTop - blockH) / 2);

		drawSelectedElement(graphics, this.selected, x + 8, cursorY, boxW, boxH);
		cursorY += boxH + 8;

		String name = fit(Component.translatable(this.selected.translationKey()).getString(), textW);
		graphics.text(this.font, Component.literal(name),
			x + w / 2 - this.font.width(name) / 2, cursorY, 0xFFFFFFFF, true);
		cursorY += 10;

		boolean markedHidden = config.isElementMarkedHidden(this.selected);
		Component state = Component.translatable(markedHidden ? "guihide.state.hidden" : "guihide.state.shown");
		graphics.text(this.font, state,
			x + w / 2 - this.font.width(state) / 2, cursorY,
			markedHidden ? 0xFFFF6666 : 0xFF66FF66, true);
		cursorY += 12;

		for (String line : descLines) {
			if (cursorY + 9 > y + h - 14) {
				break;
			}
			graphics.text(this.font, line, x + 8, cursorY, 0xFFAAAAAA, true);
			cursorY += 10;
		}

		String hint = fit(Component.translatable("guihide.screen.preview_hint").getString(), textW);
		graphics.text(this.font, Component.literal(hint),
			x + w / 2 - this.font.width(hint) / 2, y + h - 12, 0xFF707070, true);
	}

	private void drawBackdrop(GuiGraphicsExtractor g, int stageX, int stageY, float k) {
		// Sky, then ground — just enough contrast for the schematics.
		refRect(g, stageX, stageY, k, k, 0, 0, REF_W, 62, 0xFF8FB8E8);
		refRect(g, stageX, stageY, k, k, 0, 62, REF_W, 50, 0xFF6E9BD8);
		refRect(g, stageX, stageY, k, k, 0, 112, REF_W, REF_H - 112, 0xFF5E7A3C);
	}

	/**
	 * Draws the selected element alone, magnified around its own bounding
	 * box and anchored near its real screen position inside the stage.
	 * Drawing every element at once turned into visual mush at this size,
	 * so the preview focuses on one element at a time.
	 */
	private void drawSelectedElement(GuiGraphicsExtractor g, HudElementSetting setting,
			int boxX, int boxY, int boxW, int boxH) {
		float kStage = Math.min(boxW / REF_W, boxH / REF_H);
		int stageW = Math.round(REF_W * kStage);
		int stageH = Math.round(REF_H * kStage);
		int stageX = boxX + (boxW - stageW) / 2;
		int stageY = boxY + (boxH - stageH) / 2;
		drawBackdrop(g, stageX, stageY, kStage);

		int[] bb = bboxOf(setting);
		float k = Math.min(198f / bb[2], 99f / bb[3]);
		k = Math.max(1f, Math.min(5f, k));
		if (setting == HudElementSetting.EXPERIENCE_LEVEL) {
			k = Math.min(k, 2f); // its schematic is real text; huge shapes around it would look odd
		}
		float scale = kStage * k;
		float cx = bb[0] + bb[2] / 2f;
		float cy = bb[1] + bb[3] / 2f;
		int ox = Math.round(stageX + (cx - cx * k) * kStage);
		int oy = Math.round(stageY + (cy - cy * k) * kStage);

		// Keep the magnified element inside the stage.
		int x1 = ox + Math.round(bb[0] * scale);
		int x2 = ox + Math.round((bb[0] + bb[2]) * scale);
		int y1 = oy + Math.round(bb[1] * scale);
		int y2 = oy + Math.round((bb[1] + bb[3]) * scale);
		int m = 3;
		if (x1 < stageX + m) {
			ox += stageX + m - x1;
		} else if (x2 > stageX + stageW - m) {
			ox -= x2 - (stageX + stageW - m);
		}
		if (y1 < stageY + m) {
			oy += stageY + m - y1;
		} else if (y2 > stageY + stageH - m) {
			oy -= y2 - (stageY + stageH - m);
		}

		drawElementShapes(g, setting, ox, oy, scale, scale);

		x1 = ox + Math.round(bb[0] * scale);
		x2 = ox + Math.round((bb[0] + bb[2]) * scale);
		y1 = oy + Math.round(bb[1] * scale);
		y2 = oy + Math.round((bb[1] + bb[3]) * scale);
		if (GuiHideConfig.get().isElementMarkedHidden(setting)) {
			fillRect(g, x1, y1, x2, y2, 0xB3000000);
		}
		drawBorder(g, x1 - 1, y1 - 1, (x2 - x1) + 2, (y2 - y1) + 2, 0xFFFFD54A);
		drawBorder(g, stageX, stageY, stageW, stageH, 0xFF000000);
	}

	/** Bounding box of each element's schematic in reference coordinates. */
	private static int[] bboxOf(HudElementSetting setting) {
		return switch (setting) {
			case HOTBAR -> new int[]{69, 158, 182, 22};
			case CROSSHAIR -> new int[]{154, 84, 12, 12};
			case HEALTH_BAR -> new int[]{70, 140, 105, 12};
			case FOOD_BAR -> new int[]{150, 140, 103, 12};
			case ARMOR_BAR -> new int[]{70, 128, 105, 12};
			case AIR_BAR -> new int[]{154, 130, 100, 9};
			case EXPERIENCE_LEVEL -> new int[]{150, 143, 20, 10};
			case INFO_BAR -> new int[]{69, 154, 182, 3};
			case INFO_BAR_FOREGROUND -> new int[]{105, 4, 110, 4};
			case HELD_ITEM_TOOLTIP -> new int[]{128, 137, 66, 5};
			case MOUNT_HEALTH -> new int[]{128, 140, 64, 12};
			case MOB_EFFECTS -> new int[]{274, 6, 44, 28};
			case BOSS_BAR -> new int[]{80, 8, 160, 14};
			case SCOREBOARD -> new int[]{238, 42, 78, 46};
			case CHAT -> new int[]{4, 146, 110, 30};
			case PLAYER_LIST -> new int[]{94, 20, 132, 36};
			case OVERLAY_MESSAGE -> new int[]{125, 127, 70, 5};
			case TITLE_AND_SUBTITLE -> new int[]{115, 67, 88, 17};
			case SUBTITLES -> new int[]{238, 116, 78, 25};
			case DEMO_TIMER -> new int[]{137, 57, 46, 5};
			case SPECTATOR_MENU -> new int[]{105, 156, 110, 22};
			case SPECTATOR_TOOLTIP -> new int[]{133, 104, 54, 5};
			case MISC_OVERLAYS -> new int[]{0, 0, 320, 180};
		};
	}

	/** Draws one element's schematic in reference coordinates; returns its bounding box. */
	private int[] drawElementShapes(GuiGraphicsExtractor g, HudElementSetting setting,
			int bx, int by, float kx, float ky) {
		switch (setting) {
			case HOTBAR -> {
				refRect(g, bx, by, kx, ky, 69, 158, 182, 22, 0xFF3B3B3B);
				for (int i = 0; i < 9; i++) {
					refRect(g, bx, by, kx, ky, 70 + i * 20, 159, 18, 20, 0xFF5C5C5C);
				}
				refRect(g, bx, by, kx, ky, 76, 165, 6, 6, 0xFF4FE3E0);   // diamond
				refRect(g, bx, by, kx, ky, 96, 166, 6, 5, 0xFF8A5A2B);   // dirt
				refRect(g, bx, by, kx, ky, 156, 165, 6, 6, 0xFFFF3B30);  // apple
				refRect(g, bx, by, kx, ky, 159, 162, 3, 3, 0xFF4CAF50);  // apple leaf
				refRect(g, bx, by, kx, ky, 236, 163, 3, 12, 0xFFC0C0C0); // sword-ish
				refBorder(g, bx, by, kx, ky, 70, 159, 18, 20, 0xFFFFFFFF);
				return new int[]{69, 158, 182, 22};
			}
			case CROSSHAIR -> {
				refRect(g, bx, by, kx, ky, 155, 89, 10, 2, 0xD9FFFFFF);
				refRect(g, bx, by, kx, ky, 159, 85, 2, 10, 0xD9FFFFFF);
				return new int[]{154, 84, 12, 12};
			}
			case HEALTH_BAR -> {
				for (int i = 0; i < 10; i++) {
					sprite(g, bx, by, kx, ky, 72 + i * 10, 141, HEART, 1.3f,
						i < 9 ? 0xFFFF2222 : 0xFF4A4A4A);
				}
				return new int[]{70, 140, 105, 12};
			}
			case FOOD_BAR -> {
				for (int i = 0; i < 10; i++) {
					float x = 151 + i * 10;
					refRect(g, bx, by, kx, ky, x + 1, 142, 5, 6, 0xFFB26A2C);
					refRect(g, bx, by, kx, ky, x + 6, 141, 3, 3, 0xFFEDEDED);
				}
				return new int[]{150, 140, 103, 12};
			}
			case ARMOR_BAR -> {
				for (int i = 0; i < 10; i++) {
					sprite(g, bx, by, kx, ky, 72 + i * 10, 129, ARMOR_ICON, 1.2f, 0xFFE6E6E6);
				}
				return new int[]{70, 128, 105, 12};
			}
			case AIR_BAR -> {
				for (int i = 0; i < 10; i++) {
					float x = 156 + i * 9;
					refRect(g, bx, by, kx, ky, x, 131, 5, 5, 0xFFAEE2FF);
					refRect(g, bx, by, kx, ky, x + 1, 132, 3, 3, 0xFF5FA8D3);
				}
				return new int[]{154, 130, 100, 9};
			}
			case EXPERIENCE_LEVEL -> {
				int tx = bx + Math.round(160 * kx) - this.font.width("12") / 2;
				int ty = by + Math.round(144 * ky);
				g.text(this.font, "12", tx, ty, 0xFF6CFF4D, true);
				return new int[]{150, 143, 20, 10};
			}
			case INFO_BAR -> {
				refRect(g, bx, by, kx, ky, 69, 154, 182, 3, 0xFF1E1E1E);
				refRect(g, bx, by, kx, ky, 69, 154, 118, 3, 0xFF7CFC3C);
				return new int[]{69, 154, 182, 3};
			}
			case INFO_BAR_FOREGROUND -> {
				refRect(g, bx, by, kx, ky, 105, 4, 110, 4, 0xFF2E2E2E);
				refRect(g, bx, by, kx, ky, 120, 4, 3, 4, 0xFFFFFFFF);
				refRect(g, bx, by, kx, ky, 150, 4, 3, 4, 0xFF66FF66);
				refRect(g, bx, by, kx, ky, 185, 4, 3, 4, 0xFFFF6666);
				return new int[]{105, 4, 110, 4};
			}
			case HELD_ITEM_TOOLTIP -> {
				refRect(g, bx, by, kx, ky, 129, 139, 64, 3, 0xAA000000);
				refRect(g, bx, by, kx, ky, 128, 138, 64, 3, 0xFFE8E8E8);
				return new int[]{128, 137, 66, 5};
			}
			case MOUNT_HEALTH -> {
				for (int i = 0; i < 6; i++) {
					sprite(g, bx, by, kx, ky, 130 + i * 10, 141, HEART, 1.3f, 0xFFFF2222);
				}
				return new int[]{128, 140, 64, 12};
			}
			case MOB_EFFECTS -> {
				int[] colors = {0xFF35C4E8, 0xFFF26DA7, 0xFF9BE15D, 0xFFFFB74D, 0xFFBA68C8, 0xFFE8E8E8};
				for (int i = 0; i < colors.length; i++) {
					float x = 276 + (i % 3) * 14;
					float y = 6 + (i / 3) * 14;
					refRect(g, bx, by, kx, ky, x, y, 12, 12, 0xFF2A2A2A);
					refRect(g, bx, by, kx, ky, x + 3, y + 3, 6, 6, colors[i]);
				}
				return new int[]{274, 6, 44, 28};
			}
			case BOSS_BAR -> {
				refRect(g, bx, by, kx, ky, 141, 10, 38, 3, 0xAA000000);
				refRect(g, bx, by, kx, ky, 140, 9, 38, 3, 0xFFE8E8E8);
				refRect(g, bx, by, kx, ky, 80, 15, 160, 5, 0xFF7B1FA2);
				refRect(g, bx, by, kx, ky, 82, 16, 120, 3, 0xFFBA68C8);
				return new int[]{80, 8, 160, 14};
			}
			case SCOREBOARD -> {
				refRect(g, bx, by, kx, ky, 238, 42, 78, 46, 0xAA000000);
				refRect(g, bx, by, kx, ky, 243, 46, 60, 3, 0xFFC8C8C8);
				for (int i = 0; i < 4; i++) {
					float y = 54 + i * 9;
					refRect(g, bx, by, kx, ky, 243, y, 44, 2, 0xFFB0B0B0);
					refRect(g, bx, by, kx, ky, 296, y, 10, 2, 0xFFFFFF55);
				}
				return new int[]{238, 42, 78, 46};
			}
			case CHAT -> {
				refRect(g, bx, by, kx, ky, 4, 166, 96, 8, 0x99000000);
				refRect(g, bx, by, kx, ky, 8, 169, 70, 2, 0xFFD8D8D8);
				refRect(g, bx, by, kx, ky, 4, 156, 78, 8, 0x99000000);
				refRect(g, bx, by, kx, ky, 8, 159, 52, 2, 0xFFD8D8D8);
				refRect(g, bx, by, kx, ky, 4, 146, 110, 8, 0x99000000);
				refRect(g, bx, by, kx, ky, 8, 149, 84, 2, 0xFFD8D8D8);
				return new int[]{4, 146, 110, 30};
			}
			case PLAYER_LIST -> {
				refRect(g, bx, by, kx, ky, 94, 20, 132, 36, 0xAA000000);
				refBorder(g, bx, by, kx, ky, 94, 20, 132, 36, 0xFF6A6A6A);
				refRect(g, bx, by, kx, ky, 100, 24, 50, 3, 0xFFFFFFFF);
				for (int i = 0; i < 3; i++) {
					float y = 32 + i * 8;
					refRect(g, bx, by, kx, ky, 100, y, 52, 3, 0xFFD8D8D8);
					for (int b = 0; b < 5; b++) {
						refRect(g, bx, by, kx, ky, 198 + b * 4, y + 3 - (b + 1), 2, b + 1, 0xFF66FF66);
					}
				}
				return new int[]{94, 20, 132, 36};
			}
			case OVERLAY_MESSAGE -> {
				refRect(g, bx, by, kx, ky, 126, 128, 68, 3, 0xAA000000);
				refRect(g, bx, by, kx, ky, 125, 127, 68, 3, 0xFFE8E8E8);
				return new int[]{125, 127, 70, 5};
			}
			case TITLE_AND_SUBTITLE -> {
				refRect(g, bx, by, kx, ky, 116, 68, 88, 6, 0xAA000000);
				refRect(g, bx, by, kx, ky, 115, 67, 88, 6, 0xFFFFFFFF);
				refRect(g, bx, by, kx, ky, 135, 79, 50, 4, 0xFFD8D8D8);
				return new int[]{115, 67, 88, 17};
			}
			case SUBTITLES -> {
				refRect(g, bx, by, kx, ky, 246, 116, 70, 11, 0xAA000000);
				refRect(g, bx, by, kx, ky, 250, 119, 40, 2, 0xFFD8D8D8);
				refRect(g, bx, by, kx, ky, 250, 123, 28, 2, 0xFFB0B0B0);
				refRect(g, bx, by, kx, ky, 238, 130, 78, 11, 0xAA000000);
				refRect(g, bx, by, kx, ky, 242, 133, 48, 2, 0xFFD8D8D8);
				refRect(g, bx, by, kx, ky, 242, 137, 34, 2, 0xFFB0B0B0);
				return new int[]{238, 116, 78, 25};
			}
			case DEMO_TIMER -> {
				refRect(g, bx, by, kx, ky, 139, 59, 44, 3, 0xAA000000);
				refRect(g, bx, by, kx, ky, 138, 58, 44, 3, 0xFFE8E8E8);
				return new int[]{137, 57, 46, 5};
			}
			case SPECTATOR_MENU -> {
				int[] colors = {0xFF4FE3E0, 0xFFF26DA7, 0xFF9BE15D, 0xFFFFB74D, 0xFFE8E8E8};
				for (int i = 0; i < 5; i++) {
					float x = 105 + i * 22;
					refRect(g, bx, by, kx, ky, x, 156, 20, 20, 0xFF4A4A4A);
					refRect(g, bx, by, kx, ky, x + 6, 162, 8, 8, colors[i]);
				}
				return new int[]{105, 156, 110, 22};
			}
			case SPECTATOR_TOOLTIP -> {
				refRect(g, bx, by, kx, ky, 134, 105, 52, 3, 0xAA000000);
				refRect(g, bx, by, kx, ky, 133, 104, 52, 3, 0xFFD8D8D8);
				return new int[]{133, 104, 54, 5};
			}
			case MISC_OVERLAYS -> {
				refRect(g, bx, by, kx, ky, 0, 0, REF_W, 10, 0x55000000);
				refRect(g, bx, by, kx, ky, 0, REF_H - 10, REF_W, 10, 0x55000000);
				refRect(g, bx, by, kx, ky, 0, 0, 10, REF_H, 0x55000000);
				refRect(g, bx, by, kx, ky, REF_W - 10, 0, 10, REF_H, 0x55000000);
				refBorder(g, bx, by, kx, ky, 146, 76, 28, 28, 0xAA000000);
				return new int[]{0, 0, 320, 180};
			}
		}
		return null;
	}

	private void sprite(GuiGraphicsExtractor g, int bx, int by, float kx, float ky,
			float x, float y, String[] rows, float cell, int color) {
		for (int row = 0; row < rows.length; row++) {
			String line = rows[row];
			for (int col = 0; col < line.length(); col++) {
				if (line.charAt(col) == 'X') {
					refRect(g, bx, by, kx, ky, x + col * cell, y + row * cell, cell, cell, color);
				}
			}
		}
	}

	// ------------------------------------------------------------------
	// Small drawing / text helpers
	// ------------------------------------------------------------------

	private void refRect(GuiGraphicsExtractor g, int bx, int by, float kx, float ky,
			float rx, float ry, float rw, float rh, int color) {
		int x1 = bx + Math.round(rx * kx);
		int y1 = by + Math.round(ry * ky);
		int x2 = bx + Math.round((rx + rw) * kx);
		int y2 = by + Math.round((ry + rh) * ky);
		fillRect(g, x1, y1, Math.max(x2, x1 + 1), Math.max(y2, y1 + 1), color);
	}

	private void refBorder(GuiGraphicsExtractor g, int bx, int by, float kx, float ky,
			float rx, float ry, float rw, float rh, int color) {
		int x1 = bx + Math.round(rx * kx);
		int y1 = by + Math.round(ry * ky);
		int x2 = bx + Math.round((rx + rw) * kx);
		int y2 = by + Math.round((ry + rh) * ky);
		drawBorder(g, x1, y1, Math.max(1, x2 - x1), Math.max(1, y2 - y1), color);
	}

	private static void fillRect(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int color) {
		g.fill(x1, y1, x2, y2, color);
	}

	private static void drawBorder(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
		fillRect(g, x, y, x + w, y + 1, color);
		fillRect(g, x, y + h - 1, x + w, y + h, color);
		fillRect(g, x, y, x + 1, y + h, color);
		fillRect(g, x + w - 1, y, x + w, y + h, color);
	}

	private void drawCentered(GuiGraphicsExtractor graphics, Component text, int y) {
		graphics.text(this.font, text, this.width / 2 - this.font.width(text) / 2, y, 0xFFFFFFFF, true);
	}

	private void drawCenteredIn(GuiGraphicsExtractor graphics, Component text, int areaX, int areaW, int y, int color) {
		graphics.text(this.font, text, areaX + (areaW - this.font.width(text)) / 2, y, color, true);
	}

	/** Trims text to the given pixel width, adding an ellipsis when needed. */
	private String fit(String text, int maxWidth) {
		if (maxWidth <= 0 || this.font.width(text) <= maxWidth) {
			return text;
		}
		String suffix = "...";
		if (this.font.width(suffix) > maxWidth) {
			return "";
		}
		int end = text.length();
		while (end > 0 && this.font.width(text.substring(0, end) + suffix) > maxWidth) {
			end--;
		}
		return text.substring(0, end) + suffix;
	}

	/** Word-wraps text to the given pixel width, hard-breaking overlong words. */
	private List<String> wrap(String text, int maxWidth) {
		List<String> lines = new ArrayList<>();
		StringBuilder current = new StringBuilder();
		for (String word : text.split(" ")) {
			if (word.isEmpty()) {
				continue;
			}
			String candidate = current.length() == 0 ? word : current + " " + word;
			if (this.font.width(candidate) <= maxWidth) {
				current = new StringBuilder(candidate);
				continue;
			}
			if (current.length() > 0) {
				lines.add(current.toString());
			}
			while (this.font.width(word) > maxWidth && word.length() > 1) {
				int cut = 1;
				while (cut < word.length() && this.font.width(word.substring(0, cut + 1)) <= maxWidth) {
					cut++;
				}
				lines.add(word.substring(0, cut));
				word = word.substring(cut);
			}
			current = new StringBuilder(word);
		}
		if (current.length() > 0) {
			lines.add(current.toString());
		}
		return lines;
	}

	// ------------------------------------------------------------------
	// Button labels
	// ------------------------------------------------------------------

	private Component masterLabel() {
		Component label = Component.translatable(
			GuiHideConfig.get().hidden ? "guihide.screen.master_hidden" : "guihide.screen.master_shown");
		if (this.masterButtonWidth <= 0) {
			return label;
		}
		return Component.literal(fit(label.getString(), this.masterButtonWidth - 14));
	}

	private Component elementLabel(HudElementSetting setting) {
		boolean markedHidden = GuiHideConfig.get().isElementMarkedHidden(setting);
		Component label = Component.translatable(setting.translationKey())
			.append(": ")
			.append(Component.translatable(markedHidden ? "guihide.state.hidden" : "guihide.state.shown"));
		if (this.elementButtonWidth <= 0) {
			return label;
		}
		return Component.literal(fit(label.getString(), this.elementButtonWidth - 14));
	}
}
