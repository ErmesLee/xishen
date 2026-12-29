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
 * 十四神道面板（纯行为成长 + 唯一主修神道 + 神道星邀请响应入口）。
 *
 * <ul>
 *   <li><b>生存模式</b>：不显示自由加点「+」按钮；当未觉醒且某神道满 100 时，右侧显示「响应」按钮可打开神道星邀请界面</li>
 *   <li><b>创造模式</b>：保留「+」按钮（每次 +10 熟练度）以便快速测试邀请与升阶流程</li>
 *   <li><b>唯一主修</b>：已觉醒的主修神道带金色高亮边框，显示第 1~9 阶与 0~900 进度；其余 13 条仅记录普通职业熟练度（上限 100）</li>
 * </ul>
 */
public class PathScreen extends Screen {
	private static final int PANEL_W = 384;
	private static final int PANEL_H = 274;
	private static final int ROW_H = 30;
	private static final int ROWS_PER_COLUMN = 7;
	private static final int COLUMN_W = 184;
	private static final int ROWS_TOP_OFFSET = 36;
	private static final int ACTION_X_OFFSET = 148;
	private static final int BAR_W = 118;

	private final Map<PathType, Button> creativePlusButtons = new EnumMap<>(PathType.class);
	private final Map<PathType, Button> respondButtons = new EnumMap<>(PathType.class);

	public PathScreen() {
		super(Component.translatable("gui.xishen.paths.title"));
	}

	@Override
	protected void init() {
		this.creativePlusButtons.clear();
		this.respondButtons.clear();
		int left = (this.width - PANEL_W) / 2;
		int top = (this.height - PANEL_H) / 2;

		for (PathType type : PathType.ALL) {
			int index = type.ordinal();
			int column = index / ROWS_PER_COLUMN;
			int row = index % ROWS_PER_COLUMN;
			int x = left + 10 + column * COLUMN_W;
			int y = top + ROWS_TOP_OFFSET + row * ROW_H;

			Button plus = Button.builder(Component.literal("+"), button ->
					ClientPlayNetworking.send(new PathNetworking.CreativeAddProficiency(type.id())))
					.bounds(x + ACTION_X_OFFSET, y + 4, 24, 18)
					.tooltip(creativePlusTooltip())
					.build();
			this.creativePlusButtons.put(type, plus);
			this.addRenderableWidget(plus);

			Button respond = Button.builder(Component.translatable("gui.xishen.paths.respond"), button ->
					Minecraft.getInstance().setScreen(new PathInviteScreen(type)))
					.bounds(x + ACTION_X_OFFSET - 4, y + 4, 30, 18)
					.tooltip(respondTooltip())
					.build();
			this.respondButtons.put(type, respond);
			this.addRenderableWidget(respond);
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
		boolean creative = Minecraft.getInstance().player != null && Minecraft.getInstance().player.isCreative();
		PathType chosen = data.chosenPath();

		// 顶部总览
		int totalProficiency = 0;
		for (PathType t : PathType.ALL) {
			totalProficiency += data.proficiency(t);
		}
		Component summary = chosen != null
				? Component.translatable("gui.xishen.paths.summary.chosen",
						Component.translatable(chosen.translationKey()),
						data.level(chosen), PathType.MAX_LEVEL, totalProficiency)
				: Component.translatable("gui.xishen.paths.summary.unawakened",
						PathType.ACTIVATION_PROFICIENCY, totalProficiency);
		graphics.drawCenteredString(this.font, summary, this.width / 2, top + 21,
				chosen != null ? 0xF0D278 : 0xA8C0D8);

		// 底部模式/操作提示
		Component footer;
		if (creative) {
			footer = Component.translatable("gui.xishen.paths.footer.creative", PathValues.CREATIVE_PROFICIENCY_STEP);
		} else if (chosen != null) {
			footer = Component.translatable("gui.xishen.paths.footer.chosen");
		} else {
			footer = Component.translatable("gui.xishen.paths.footer.survival", PathType.ACTIVATION_PROFICIENCY);
		}
		graphics.drawString(this.font, footer, left + 10, top + PANEL_H - 20, 0xB8BEC8, false);

		PathType hovered = null;

		for (PathType type : PathType.ALL) {
			int index = type.ordinal();
			int column = index / ROWS_PER_COLUMN;
			int row = index % ROWS_PER_COLUMN;
			int x = left + 10 + column * COLUMN_W;
			int y = top + ROWS_TOP_OFFSET + row * ROW_H;

			int proficiency = data.proficiency(type);
			int cap = data.maxProficiency(type);
			boolean isMain = data.isChosen(type);
			boolean canRespond = data.canRespondInvite(type);
			boolean maxed = proficiency >= cap;

			// 主修神道或待响应邀请高亮底框
			if (isMain) {
				graphics.fill(x - 2, y - 2, x + 174, y + 26, 0x33D8B24C);
				graphics.fill(x - 2, y - 2, x + 174, y - 1, 0xCCFFD966);
				graphics.fill(x - 2, y + 25, x + 174, y + 26, 0xCCFFD966);
			} else if (canRespond) {
				graphics.fill(x - 2, y - 2, x + 174, y + 26, 0x2A5CC8FF);
				graphics.fill(x - 2, y - 2, x + 174, y - 1, 0xAA78D6FF);
				graphics.fill(x - 2, y + 25, x + 174, y + 26, 0xAA78D6FF);
			}

			// 代表色方块 + 汉字
			int color = (isMain || canRespond) ? type.color() : darken(type.color(), 0.45F);
			graphics.fill(x, y, x + 20, y + 20, 0xFF000000 | color);
			graphics.fill(x + 1, y + 1, x + 19, y + 19, 0xFF000000 | darken(color, 0.55F));
			graphics.drawCenteredString(this.font, type.zhName(), x + 10, y + 6, 0xFFFFFF);

			// 名字
			int nameColor = isMain ? 0xFFE57F : (data.hasChosenPath() ? 0xA8A8B0 : 0xFFFFFF);
			graphics.drawString(this.font, Component.translatable(type.translationKey()), x + 26, y + 1, nameColor, false);

			// 状态文字 + 右对齐熟练度数字
			String status;
			int statusColor;
			if (isMain) {
				status = Component.translatable("gui.xishen.paths.tier.main", data.level(type), PathType.MAX_LEVEL).getString();
				statusColor = 0xF5D97E;
			} else if (canRespond) {
				status = Component.translatable("gui.xishen.paths.invite_ready").getString();
				statusColor = 0x7CE0FF;
			} else if (data.hasChosenPath()) {
				status = Component.translatable("gui.xishen.paths.ordinary").getString();
				statusColor = 0x787882;
			} else {
				status = Component.translatable("gui.xishen.paths.inactive", proficiency, PathType.ACTIVATION_PROFICIENCY).getString();
				statusColor = 0x909098;
			}
			String numbers = proficiency + " / " + cap;
			int numX = x + 26 + BAR_W - this.font.width(numbers);
			graphics.drawString(this.font, status, x + 26, y + 11, statusColor, false);
			graphics.drawString(this.font, numbers, numX, y + 11, 0x7A7A84, false);

			// 进度条
			int barX = x + 26;
			int barY = y + 22;
			int filled;
			if (maxed) {
				filled = BAR_W;
			} else if (isMain) {
				int within = proficiency % PathType.PROFICIENCY_PER_LEVEL;
				filled = (int) Math.round(BAR_W * (within / (double) PathType.PROFICIENCY_PER_LEVEL));
			} else {
				filled = (int) Math.round(BAR_W * (proficiency / (double) PathType.ACTIVATION_PROFICIENCY));
			}
			graphics.fill(barX, barY, barX + BAR_W, barY + 2, 0xFF2A2A2A);
			if (filled > 0) {
				int barColor = isMain ? (0xFF000000 | type.color())
						: (canRespond ? 0xFF66D8FF : (0xFF000000 | darken(type.color(), 0.75F)));
				graphics.fill(barX, barY, barX + filled, barY + 2, barColor);
			}

			// 按钮显示切换：待响应邀请优先显示「响应」；其余情况仅创造模式显示「+」
			Button respond = this.respondButtons.get(type);
			Button plus = this.creativePlusButtons.get(type);
			if (respond != null) {
				respond.visible = canRespond;
				respond.active = canRespond;
			}
			if (plus != null) {
				boolean showPlus = creative && !canRespond;
				plus.visible = showPlus;
				plus.active = showPlus && !maxed;
			}

			int hoverEnd = (canRespond || creative) ? (x + ACTION_X_OFFSET - 6) : (x + 172);
			if (mouseX >= x && mouseX < hoverEnd && mouseY >= y && mouseY < y + ROW_H - 4) {
				hovered = type;
			}
		}

		super.render(graphics, mouseX, mouseY, partialTick);

		if (hovered != null) {
			graphics.renderComponentTooltip(this.font, List.of(
					Component.translatable(hovered.translationKey()),
					Component.translatable("gui.xishen.paths.source", Component.translatable(hovered.sourceKey()))
							.withStyle(ChatFormatting.GRAY),
					Component.translatable("gui.xishen.paths.prof", data.proficiency(hovered),
							data.maxProficiency(hovered)).withStyle(ChatFormatting.DARK_GRAY)
			), mouseX, mouseY);
		}
	}

	private static Tooltip creativePlusTooltip() {
		return Tooltip.create(Component.translatable("gui.xishen.paths.creative_plus.tip",
				PathValues.CREATIVE_PROFICIENCY_STEP));
	}

	private static Tooltip respondTooltip() {
		return Tooltip.create(Component.translatable("gui.xishen.paths.respond.tip",
				PathValues.DECLINE_INVITE_PENALTY));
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
