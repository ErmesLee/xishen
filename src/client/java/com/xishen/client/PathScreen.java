package com.xishen.client;

import com.xishen.path.PathAttachments;
import com.xishen.path.PathData;
import com.xishen.path.PathNetworking;
import com.xishen.path.PathRoute;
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
 * 十四神道面板（原版 Minecraft 像素风：#C6C6C6 倒角石板窗口 + 凹陷物品槽 + 真实像素道具图标 + 经验条风格进度条）。
 * 已觉醒的主修神道行会显示抽中的细分路径，并提供「技能」按钮进入 1~9 阶原著技能总览。
 */
public class PathScreen extends Screen {
	private static final int PANEL_W = 380;
	private static final int PANEL_H = 278;
	private static final int ROW_H = 30;
	private static final int ROWS_PER_COLUMN = 7;
	private static final int COLUMN_W = 184;
	private static final int ROWS_TOP_OFFSET = 38;
	private static final int ACTION_X_OFFSET = 147;
	private static final int BAR_W = 114;
	private static final int BAR_W_WIDE = 144;

	private final Map<PathType, Button> creativePlusButtons = new EnumMap<>(PathType.class);
	private final Map<PathType, Button> respondButtons = new EnumMap<>(PathType.class);
	private final Map<PathType, Button> skillButtons = new EnumMap<>(PathType.class);

	public PathScreen() {
		super(Component.translatable("gui.xishen.paths.title"));
	}

	@Override
	protected void init() {
		this.creativePlusButtons.clear();
		this.respondButtons.clear();
		this.skillButtons.clear();
		int left = (this.width - PANEL_W) / 2;
		int top = (this.height - PANEL_H) / 2;

		for (PathType type : PathType.ALL) {
			int index = type.ordinal();
			int column = index / ROWS_PER_COLUMN;
			int row = index % ROWS_PER_COLUMN;
			int x = left + 11 + column * COLUMN_W;
			int y = top + ROWS_TOP_OFFSET + row * ROW_H;

			Button plus = Button.builder(Component.literal("+"), button ->
					ClientPlayNetworking.send(new PathNetworking.CreativeAddProficiency(type.id())))
					.bounds(x + ACTION_X_OFFSET, y + 4, 24, 18)
					.tooltip(creativePlusTooltip())
					.build();
			this.creativePlusButtons.put(type, plus);
			this.addRenderableWidget(plus);

			Button respond = Button.builder(Component.translatable("gui.xishen.paths.respond"), button -> {
				PathData d = clientData();
				PathRoute r = (d.pendingInvite() == type) ? d.pendingRoute() : PathRoute.defaultFor(type);
				Minecraft.getInstance().setScreen(new PathInviteScreen(type, r));
			})
					.bounds(x + ACTION_X_OFFSET - 4, y + 4, 29, 18)
					.tooltip(respondTooltip())
					.build();
			this.respondButtons.put(type, respond);
			this.addRenderableWidget(respond);

			Button skills = Button.builder(Component.translatable("gui.xishen.paths.skills"), button ->
					Minecraft.getInstance().setScreen(new PathSkillScreen(this)))
					.bounds(x + ACTION_X_OFFSET - 4, y + 4, 29, 18)
					.tooltip(Tooltip.create(Component.translatable("gui.xishen.paths.skills.tip")))
					.build();
			this.skillButtons.put(type, skills);
			this.addRenderableWidget(skills);
		}

		this.addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> this.onClose())
				.bounds(left + PANEL_W - 72, top + PANEL_H - 26, 62, 18).build());
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.renderBackground(graphics, mouseX, mouseY, partialTick);

		int left = (this.width - PANEL_W) / 2;
		int top = (this.height - PANEL_H) / 2;

		VanillaPixelGui.drawVanillaWindow(graphics, left, top, PANEL_W, PANEL_H);

		int titleW = this.font.width(this.title);
		graphics.drawString(this.font, this.title, left + (PANEL_W - titleW) / 2, top + 8, VanillaPixelGui.TEXT_DARK, false);

		PathData data = clientData();
		boolean creative = Minecraft.getInstance().player != null && Minecraft.getInstance().player.isCreative();
		PathType chosen = data.chosenPath();
		PathRoute chosenRoute = data.chosenRoute();

		int totalProficiency = 0;
		for (PathType t : PathType.ALL) {
			totalProficiency += data.proficiency(t);
		}
		Component summary;
		if (chosen != null) {
			String routeLabel = chosenRoute != null ? "·" + chosenRoute.zhName() : "";
			summary = Component.translatable("gui.xishen.paths.summary.chosen",
					Component.translatable(chosen.translationKey()).getString() + routeLabel,
					data.level(chosen), PathType.MAX_LEVEL, totalProficiency);
		} else {
			summary = Component.translatable("gui.xishen.paths.summary.unawakened",
					PathType.ACTIVATION_PROFICIENCY, totalProficiency);
		}
		int sumW = this.font.width(summary);
		graphics.drawString(this.font, summary, left + (PANEL_W - sumW) / 2, top + 20,
				chosen != null ? 0xFF7A5200 : VanillaPixelGui.TEXT_MUTED, false);

		VanillaPixelGui.drawPixelDivider(graphics, left + 8, top + 32, PANEL_W - 16);
		VanillaPixelGui.drawPixelDivider(graphics, left + 8, top + PANEL_H - 32, PANEL_W - 16);

		Component footer;
		if (creative) {
			footer = Component.translatable("gui.xishen.paths.footer.creative", PathValues.CREATIVE_PROFICIENCY_STEP);
		} else if (chosen != null) {
			footer = Component.translatable("gui.xishen.paths.footer.chosen");
		} else {
			footer = Component.translatable("gui.xishen.paths.footer.survival", PathType.ACTIVATION_PROFICIENCY);
		}
		graphics.drawString(this.font, footer, left + 10, top + PANEL_H - 21, VanillaPixelGui.TEXT_MUTED, false);

		PathType hovered = null;

		for (PathType type : PathType.ALL) {
			int index = type.ordinal();
			int column = index / ROWS_PER_COLUMN;
			int row = index % ROWS_PER_COLUMN;
			int x = left + 11 + column * COLUMN_W;
			int y = top + ROWS_TOP_OFFSET + row * ROW_H;

			int proficiency = data.proficiency(type);
			int cap = data.maxProficiency(type);
			boolean isMain = data.isChosen(type);
			boolean canRespond = data.canRespondInvite(type);
			boolean maxed = proficiency >= cap;
			boolean showSkillBtn = isMain && !creative;
			boolean hasActionBtn = canRespond || showSkillBtn || creative;
			int rowBarW = hasActionBtn ? BAR_W : BAR_W_WIDE;

			if (isMain) {
				VanillaPixelGui.drawRaisedCard(graphics, x - 1, y - 1, 176, 27,
						VanillaPixelGui.GOLD_BG, VanillaPixelGui.GOLD_LIGHT, VanillaPixelGui.GOLD_OUTER);
			} else if (canRespond) {
				VanillaPixelGui.drawRaisedCard(graphics, x - 1, y - 1, 176, 27,
						VanillaPixelGui.INVITE_BG, VanillaPixelGui.INVITE_LIGHT, VanillaPixelGui.INVITE_OUTER);
			} else {
				VanillaPixelGui.drawRaisedCard(graphics, x - 1, y - 1, 176, 27,
						0xFFB8B8B8, 0xFFD8D8D8, 0xFF7A7A7A);
			}

			int slotBg = isMain ? 0xFFA68D56 : (canRespond ? 0xFF6B8EA3 : VanillaPixelGui.SLOT_BG);
			VanillaPixelGui.drawRecessedBox(graphics, x + 2, y + 2, 20, 20, slotBg);
			graphics.renderItem(VanillaPixelGui.iconFor(type), x + 4, y + 4);

			int nameColor = isMain ? 0xFF6B4300 : (canRespond ? 0xFF104868 : VanillaPixelGui.TEXT_DARK);
			String displayName = Component.translatable(type.translationKey()).getString();
			if (isMain && chosenRoute != null) {
				displayName = displayName + "·" + chosenRoute.zhName();
			}
			graphics.drawString(this.font, displayName, x + 26, y + 2, nameColor, false);

			String numbers = proficiency + "/" + cap;
			int numX = x + 26 + rowBarW - this.font.width(numbers);
			graphics.drawString(this.font, numbers, numX, y + 2, VanillaPixelGui.TEXT_MUTED, false);

			String status;
			int statusColor;
			if (isMain) {
				status = Component.translatable("gui.xishen.paths.tier.main", data.level(type), PathType.MAX_LEVEL).getString();
				statusColor = 0xFF8C5B00;
			} else if (canRespond) {
				status = Component.translatable("gui.xishen.paths.invite_ready").getString();
				statusColor = 0xFF166896;
			} else if (data.hasChosenPath()) {
				status = Component.translatable("gui.xishen.paths.ordinary").getString();
				statusColor = 0xFF6A6A6A;
			} else {
				status = Component.translatable("gui.xishen.paths.inactive", proficiency, PathType.ACTIVATION_PROFICIENCY).getString();
				statusColor = 0xFF5A5A5A;
			}
			graphics.drawString(this.font, status, x + 26, y + 11, statusColor, false);

			double ratio;
			if (maxed) {
				ratio = 1.0;
			} else if (isMain) {
				ratio = (proficiency % PathType.PROFICIENCY_PER_LEVEL) / (double) PathType.PROFICIENCY_PER_LEVEL;
			} else {
				ratio = proficiency / (double) PathType.ACTIVATION_PROFICIENCY;
			}
			int barMain = isMain ? 0xFFD99E1E : (canRespond ? 0xFF289AD6 : 0xFF56A832);
			int barLight = isMain ? 0xFFFFD864 : (canRespond ? 0xFF7CD8FF : 0xFF8EE05A);
			VanillaPixelGui.drawPixelBar(graphics, x + 26, y + 20, rowBarW, ratio, barMain, barLight);

			Button respond = this.respondButtons.get(type);
			Button plus = this.creativePlusButtons.get(type);
			Button skill = this.skillButtons.get(type);
			if (respond != null) {
				respond.visible = canRespond;
				respond.active = canRespond;
			}
			if (skill != null) {
				// 生存模式在主修行直接显示「技能」按钮；创造模式若满阶也显示「技能」按钮
				boolean showSkill = isMain && (!creative || maxed);
				skill.visible = showSkill;
				skill.active = showSkill;
			}
			if (plus != null) {
				boolean showPlus = creative && !canRespond && !(isMain && maxed);
				plus.visible = showPlus;
				plus.active = showPlus && !maxed;
			}

			int hoverEnd = hasActionBtn ? (x + ACTION_X_OFFSET - 6) : (x + 174);
			if (mouseX >= x && mouseX < hoverEnd && mouseY >= y && mouseY < y + ROW_H - 4) {
				hovered = type;
			}
		}

		super.render(graphics, mouseX, mouseY, partialTick);

		if (hovered != null) {
			List<Component> tip = new java.util.ArrayList<>();
			tip.add(Component.translatable(hovered.translationKey()));
			if (data.isChosen(hovered) && chosenRoute != null) {
				tip.add(Component.literal("路径：" + chosenRoute.zhName()
						+ (chosenRoute.isRare() ? " ★稀有★" : "") + "（点击右侧「技能」查看 1~9 阶）")
						.withStyle(ChatFormatting.GOLD));
			}
			tip.add(Component.translatable("gui.xishen.paths.source", Component.translatable(hovered.sourceKey()))
					.withStyle(ChatFormatting.GRAY));
			tip.add(Component.translatable("gui.xishen.paths.prof", data.proficiency(hovered),
					data.maxProficiency(hovered)).withStyle(ChatFormatting.DARK_GRAY));
			graphics.renderComponentTooltip(this.font, tip, mouseX, mouseY);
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
