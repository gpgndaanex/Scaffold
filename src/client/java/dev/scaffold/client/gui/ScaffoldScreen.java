package dev.scaffold.client.gui;

import dev.scaffold.client.module.Module;
import dev.scaffold.client.module.Modules;
import dev.scaffold.client.setting.Setting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class ScaffoldScreen extends Screen {
	private static final int WIDTH = 420;
	private static final int HEIGHT = 300;
	private static final int HEADER = 34;
	private static final int LIST_WIDTH = 156;
	private static final int ROW_HEIGHT = 34;
	private static final int ROW_GAP = 6;

	private static final int BACKDROP = 0xC00B0414;
	private static final int PANEL = 0xF0140A22;
	private static final int HEADER_BG = 0xF01E0B33;
	private static final int CARD = 0xFF1B0F2B;
	private static final int CARD_ACTIVE = 0xFF2A1544;
	private static final int ACCENT = 0xFFA855F7;
	private static final int TEXT = 0xFFEDE4FF;
	private static final int MUTED = 0xFF9C8CB5;

	private Module selected;

	public ScaffoldScreen() {
		super(Component.literal("Scaffold"));
	}

	@Override
	protected void init() {
		if (selected == null && !Modules.MANAGER.getModules().isEmpty()) {
			selected = Modules.MANAGER.getModules().get(0);
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		graphics.fill(0, 0, this.width, this.height, BACKDROP);
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		renderBackground(graphics, mouseX, mouseY, partialTick);

		int left = left();
		int top = top();
		int right = left + WIDTH;
		int bottom = top + HEIGHT;

		graphics.fill(left, top, right, bottom, PANEL);
		graphics.fill(left, top, right, top + HEADER, HEADER_BG);
		graphics.fill(left, top + HEADER - 2, right, top + HEADER, ACCENT);
		graphics.fill(left + 8, top + 8, left + 10, top + 26, ACCENT);

		graphics.drawString(this.font, "SCAFFOLD", left + 16, top + 7, ACCENT, false);
		graphics.drawString(this.font, "bridge assistant", left + 16, top + 20, MUTED, false);

		int row = 0;

		for (Module module : Modules.MANAGER.getModules()) {
			int rowY = rowY(row);
			boolean hovered = inside(mouseX, mouseY, listX(), rowY, LIST_WIDTH - 20, ROW_HEIGHT);
			boolean current = module == selected;

			graphics.fill(listX(), rowY, listX() + LIST_WIDTH - 20, rowY + ROW_HEIGHT, current ? CARD_ACTIVE : CARD);

			if (current) {
				graphics.fill(listX(), rowY, listX() + 3, rowY + ROW_HEIGHT, ACCENT);
			}

			int nameColor = hovered || current ? TEXT : MUTED;
			graphics.drawString(this.font, module.getName(), listX() + 12, rowY + 8, nameColor, false);
			graphics.drawString(this.font, module.isEnabled() ? "ENABLED" : "DISABLED", listX() + 12, rowY + 20,
					module.isEnabled() ? ACCENT : MUTED, false);

			int toggleX = listX() + LIST_WIDTH - 20 - 42;
			graphics.fill(toggleX, rowY + 12, toggleX + 30, rowY + 22, module.isEnabled() ? ACCENT : CARD_ACTIVE);
			graphics.fill(toggleX + (module.isEnabled() ? 16 : 2), rowY + 14,
					toggleX + (module.isEnabled() ? 28 : 14), rowY + 20, TEXT);

			row++;
		}

		graphics.drawString(this.font, "Right Shift: GUI    R: toggle Scaffold    Esc: close",
				left + 12, bottom - 14, MUTED, false);

		if (selected == null) {
			return;
		}

		graphics.drawString(this.font, selected.getName(), panelX(), top + HEADER + 12, TEXT, false);
		graphics.drawString(this.font, selected.getDescription(), panelX(), top + HEADER + 26, MUTED, false);

		int index = 0;

		for (Setting<?> setting : selected.getSettings()) {
			int settingY = settingsTop() + index * 22;
			boolean hovered = inside(mouseX, mouseY, panelX() - 4, settingY - 3, WIDTH - LIST_WIDTH - 30, 20);

			graphics.fill(panelX() - 4, settingY - 3, right - 12, settingY + 15, hovered ? CARD_ACTIVE : CARD);
			graphics.drawString(this.font, setting.getName(), panelX() + 4, settingY + 1, hovered ? TEXT : MUTED, false);

			String value = setting.displayValue();
			graphics.drawString(this.font, value, right - 20 - this.font.width(value), settingY + 1, ACCENT, false);
			index++;
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		int row = 0;

		for (Module module : Modules.MANAGER.getModules()) {
			int rowY = rowY(row);

			if (inside(event.x(), event.y(), listX(), rowY, LIST_WIDTH - 20, ROW_HEIGHT)) {
				selected = module;

				if (event.x() >= listX() + LIST_WIDTH - 20 - 42) {
					module.toggle();
				}

				return true;
			}

			row++;
		}

		if (selected != null) {
			int index = 0;

			for (Setting<?> setting : selected.getSettings()) {
				int settingY = settingsTop() + index * 22;

				if (inside(event.x(), event.y(), panelX() - 4, settingY - 3, WIDTH - LIST_WIDTH - 30, 20)) {
					setting.click(event.button());
					return true;
				}

				index++;
			}
		}

		return super.mouseClicked(event, doubleClick);
	}

	private boolean inside(double mouseX, double mouseY, int x, int y, int width, int height) {
		return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
	}

	private int left() {
		return (this.width - WIDTH) / 2;
	}

	private int top() {
		return (this.height - HEIGHT) / 2;
	}

	private int listX() {
		return left() + 10;
	}

	private int rowY(int index) {
		return top() + HEADER + 12 + index * (ROW_HEIGHT + ROW_GAP);
	}

	private int panelX() {
		return left() + 10 + LIST_WIDTH;
	}

	private int settingsTop() {
		return top() + HEADER + 56;
	}
}
