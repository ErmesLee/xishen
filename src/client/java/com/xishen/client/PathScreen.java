package com.xishen.client;

import com.xishen.path.PathAttachments;
import com.xishen.path.PathData;
import com.xishen.path.PathNetworking;
import com.xishen.path.PathType;
import com.xishen.path.PathValues;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * 十四神道面板：两列展示全部 14 条神道的代表色、名称、阶数、熟练度进度条与「+」加点按钮。
 *
 * <ul>
 *   <li>熟练度 0~99：未激活，进度条按 0~100 推进</li>
 *   <li>熟练度 100~899：第 1~8 阶，进度条按当前阶内 0~100 推进</li>
 *   <li>熟练度 900（满阶）：第 9 阶，进度条保持满格</li>
 *   <li>点「+」消耗 1 点加点换取 +{@link PathValues#PROFICIENCY_PER_POINT} 熟练度（创造模式不消耗）</li>
 * </ul>
 */
public class PathScreen extends Screen {
	private static final int PANEL_W = 368;
	private static final int PANEL_H = 274;
	private static final int ROW_H = 30;
	private static final int ROWS_PER_COLUMN = 7;
	private static final int COLUMN_W = 176;
	private static final int ROWS_TOP_OFFSET = 36;
	private static final int PLUS_X_OFFSET = 148;
	private static final int BAR_W = 118;

	private final Map<PathType, Button> plusButtons = new EnumMap<>(PathType.class);

	public PathScreen() {
		super(Component.translatable("gui.xishen.paths.title"));
	}

	@Override
	protected void init() {
		this.plusButtons.clear();
		int left = (this.width - PANEL_W) / 2;
		int top = (this.height - PANEL_H) / 2;

		for (PathType type : PathType.ALL) {
			int index = type.ordinal();
			int column = index / ROWS_PER_COLUMN;
			int row = index % ROWS_PER_COLUMN;
			int x = left + 10 + column * COLUMN_W;
			int y = top + ROWS_TOP_OFFSET + row * ROW_H;

			Button plus = Button.builder(Component.literal("+"), button ->
					ClientPlayNetworking.send(new PathNetworking.SpendPoint(type.id())))
					.bounds(x + PLUS_X_OFFSET, y + 4, 18, 18)
					.tooltip(plusTooltip())
					.build();
			this.plusButtons.put(type, plus);
			this.addRenderableWidget(plus);
		}

		this.addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> this.onClose())
				.bounds(left + PANEL_W - 74, top + PANEL_H - 25, 64, 18).build());
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.renderBackground(graphics, mouseX, mouseY, partialTick);

		int left = (this.width - PANEL_W) / 2;
		int top = (this.height - PANEL_H) / 2;

		// 面板底 + 外框 + 底部信息栏分隔线
		graphics.fill(left, top, left + PANEL_W, top + PANEL_H, 0xE0101014);
		graphics.fill(left, top, left + PANEL_W, top + 1, 0xFF6A6A6A);
		graphics.fill(left, top + PANEL_H - 1, left + PANEL_W, top + PANEL_H, 0xFF6A6A6A);
		graphics.fill(left, top, left + 1, top + PANEL_H, 0xFF6A6A6A);
		graphics.fill(left + PANEL_W - 1, top, left + PANEL_W, top + PANEL_H, 0xFF6A6A6A);
		graphics.fill(left + 8, top + PANEL_H - 30, left + PANEL_W - 8, top + PANEL_H - 29, 0xFF3A3A44);

		graphics.drawCenteredString(this.font, this.title, this.width / 2, top + 8, 0xFFFFFF);

		PathData data = clientData();
		PathType hovered = null;

		int activatedCount = 0;
		int totalProficiency = 0;
		int totalLevel = 0;
		for (PathType t : PathType.ALL) {
			int prof = data.proficiency(t);
			totalProficiency += prof;
			totalLevel += data.level(t);
			if (prof >= PathType.ACTIVATION_PROFICIENCY) {
				activatedCount++;
			}
		}
		String summary = Component.translatable("gui.xishen.paths.summary",
				activatedCount, PathType.COUNT,
				totalProficiency, PathType.MAX_PROFICIENCY * PathType.COUNT,
				String.format("%.1f", totalLevel / (double) PathType.COUNT)).getString();
		graphics.drawCenteredString(this.font, summary, this.width / 2, top + 21, 0xA8C0D8);

		boolean creative = Minecraft.getInstance().player != null && Minecraft.getInstance().player.isCreative();
		String points = creative
				? Component.translatable("gui.xishen.paths.points.creative").getString()
				: Component.translatable("gui.xishen.paths.points", data.points()).getString();
		graphics.drawString(this.font, points, left + 10, top + PANEL_H - 20, 0xC8C8C8, false);

		for (PathType type : PathType.ALL) {
			int index = type.ordinal();
			int column = index / ROWS_PER_COLUMN;
			int row = index % ROWS_PER_COLUMN;
			int x = left + 10 + column * COLUMN_W;
			int y = top + ROWS_TOP_OFFSET + row * ROW_H;

			int proficiency = data.proficiency(type);
			int level = data.level(type);
			boolean activated = proficiency >= PathType.ACTIVATION_PROFICIENCY;
			boolean maxed = proficiency >= PathType.MAX_PROFICIENCY;

			// 代表色方块 + 汉字（激活后提亮）
			int color = activated ? type.color() : darken(type.color(), 0.45F);
			graphics.fill(x, y, x + 20, y + 20, 0xFF000000 | color);
			graphics.fill(x + 1, y + 1, x + 19, y + 19, 0xFF000000 | darken(color, 0.55F));
			graphics.drawCenteredString(this.font, type.zhName(), x + 10, y + 6, 0xFFFFFF);

			// 名字
			graphics.drawString(this.font, Component.translatable(type.translationKey()), x + 26, y + 1, 0xFFFFFF, false);

			// 状态 + 右对齐熟练度数字（避免与「+」按钮重叠）
			String status = activated
					? Component.translatable("gui.xishen.paths.tier", level, PathType.MAX_LEVEL).getString()
					: Component.translatable("gui.xishen.paths.inactive", proficiency, PathType.ACTIVATION_PROFICIENCY).getString();
			String numbers = proficiency + " / " + PathType.MAX_PROFICIENCY;
			int numX = x + 26 + BAR_W - this.font.width(numbers);
			graphics.drawString(this.font, status, x + 26, y + 11, activated ? 0xE0E0A0 : 0x909090, false);
			graphics.drawString(this.font, numbers, numX, y + 11, 0x808088, false);

			// 进度条：满阶保持满格，否则按当前 0~100 阶内进度显示
			int barX = x + 26;
			int barY = y + 22;
			int filled;
			if (maxed) {
				filled = BAR_W;
			} else {
				int within = activated ? (proficiency % PathType.PROFICIENCY_PER_LEVEL) : proficiency;
				filled = (int) Math.round(BAR_W * (within / (double) PathType.PROFICIENCY_PER_LEVEL));
			}
			graphics.fill(barX, barY, barX + BAR_W, barY + 2, 0xFF2A2A2A);
			if (filled > 0) {
				graphics.fill(barX, barY, barX + filled, barY + 2, 0xFF000000 | type.color());
			}

			// 悬停行信息区域排除「+」按钮，防止双 Tooltip 重叠
			if (mouseX >= x && mouseX < x + PLUS_X_OFFSET - 2 && mouseY >= y && mouseY < y + ROW_H - 4) {
				hovered = type;
			}

			Button plus = this.plusButtons.get(type);
			if (plus != null) {
				plus.active = (creative || data.points() > 0) && !maxed;
			}
		}

		super.render(graphics, mouseX, mouseY, partialTick);

		if (hovered != null) {
			graphics.renderComponentTooltip(this.font, List.of(
					Component.translatable(hovered.translationKey()),
					Component.translatable("gui.xishen.paths.source", Component.translatable(hovered.sourceKey()))
							.withStyle(ChatFormatting.GRAY),
					Component.translatable("gui.xishen.paths.prof", data.proficiency(hovered),
							PathType.MAX_PROFICIENCY).withStyle(ChatFormatting.DARK_GRAY)
			), mouseX, mouseY);
		}
	}

	private static Tooltip plusTooltip() {
		return Tooltip.create(Component.translatable("gui.xishen.paths.plus.tip",
				PathType.MAX_PROFICIENCY, PathType.PROFICIENCY_PER_LEVEL));
	}

	private static int darken(int color, float factor) {
		int r = (int) (((color >> 16) & 0xFF) * factor);
		int g = (int) (((color >> 8) & 0xFF) * factor);
		int b = (int) ((color & 0xFF) * factor);
		return (r << 16) | (g << 8) | b;
	}

	private PathData clientData() {
		Player player = Minecraft.getInstance().player;
		if (player == null) {
			return PathData.empty();
		}
		return player.getAttachedOrCreate(PathAttachments.PATH_DATA);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
