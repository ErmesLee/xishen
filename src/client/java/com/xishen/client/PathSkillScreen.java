package com.xishen.client;

import com.xishen.path.PathAttachments;
import com.xishen.path.PathData;
import com.xishen.path.PathRoute;
import com.xishen.path.PathType;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Player;

import java.util.List;

/**
 * 1~9 阶神道路径技能总览界面（原版 Minecraft 像素风）：
 * 展示当前绑定路径的 9 个原著阶位技能、灰界灰蚀抗性档位与 R/V/G 三键主动技绑定。
 */
public class PathSkillScreen extends Screen {
	private static final int PANEL_W = 368;
	private static final int PANEL_H = 262;

	private final Screen parent;

	public PathSkillScreen(Screen parent) {
		super(Component.translatable("gui.xishen.skills.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		int left = (this.width - PANEL_W) / 2;
		int top = (this.height - PANEL_H) / 2;

		this.addRenderableWidget(Button.builder(Component.translatable("gui.back"), button ->
				Minecraft.getInstance().setScreen(this.parent))
				.bounds(left + 12, top + PANEL_H - 26, 66, 18).build());

		this.addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> this.onClose())
				.bounds(left + PANEL_W - 78, top + PANEL_H - 26, 66, 18).build());
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.renderBackground(graphics, mouseX, mouseY, partialTick);

		int left = (this.width - PANEL_W) / 2;
		int top = (this.height - PANEL_H) / 2;
		VanillaPixelGui.drawVanillaWindow(graphics, left, top, PANEL_W, PANEL_H);

		Player player = Minecraft.getInstance().player;
		PathData data = player == null ? PathData.empty() : player.getAttachedOrCreate(PathAttachments.PATH_DATA);
		PathType path = data.chosenPath();
		PathRoute route = data.chosenRoute();
		int lv = data.chosenLevel();

		if (path == null || route == null) {
			graphics.drawCenteredString(this.font, Component.translatable("message.xishen.skill.unawakened"),
					this.width / 2, top + 110, VanillaPixelGui.TEXT_DARK);
			super.render(graphics, mouseX, mouseY, partialTick);
			return;
		}

		// 顶部图标槽 + 路径标题
		VanillaPixelGui.drawRecessedBox(graphics, left + 12, top + 10, 22, 22, 0xFFA68D56);
		graphics.renderItem(VanillaPixelGui.iconFor(path), left + 15, top + 13);

		String head = Component.translatable(path.translationKey()).getString()
				+ " · " + route.zhName() + (route.isRare() ? " ★稀有★" : "")
				+ "   第 " + lv + " / 9 阶";
		graphics.drawString(this.font, head, left + 40, top + 12, 0xFF6B4300, false);

		// 灰界灰蚀抗性说明
		String grayRes = grayResistanceText(lv);
		graphics.drawString(this.font, grayRes, left + 40, top + 23, VanillaPixelGui.TEXT_MUTED, false);

		VanillaPixelGui.drawPixelDivider(graphics, left + 10, top + 36, PANEL_W - 20);

		// 三键主动技摘要条（[R] 秘技 / [V] 4阶领域 / [G] 6阶权柄）
		int keyY = top + 41;
		int slotW = 112;
		drawActiveBanner(graphics, left + 12, keyY, slotW, "[R] 秘技", route.skillName(Math.min(Math.max(1, lv), 3)), lv >= 1, "1阶");
		drawActiveBanner(graphics, left + 128, keyY, slotW, "[V] 领域", route.skillName(4), lv >= 4, "4阶");
		drawActiveBanner(graphics, left + 244, keyY, slotW, "[G] 权柄", route.skillName(lv >= 8 ? 8 : (lv >= 7 ? 7 : 6)), lv >= 6, "6阶");

		// 3×3 九阶原著技能像素卡片网格
		int gridTop = top + 72;
		int cardW = 112;
		int cardH = 38;
		for (int tier = 1; tier <= 9; tier++) {
			int col = (tier - 1) % 3;
			int row = (tier - 1) / 3;
			int cx = left + 12 + col * (cardW + 4);
			int cy = gridTop + row * (cardH + 4);
			boolean unlocked = lv >= tier;
			boolean milestone = (tier == 4 || tier == 6 || tier == 9);

			if (unlocked && milestone) {
				VanillaPixelGui.drawRaisedCard(graphics, cx, cy, cardW, cardH,
						VanillaPixelGui.GOLD_BG, VanillaPixelGui.GOLD_LIGHT, VanillaPixelGui.GOLD_OUTER);
			} else if (unlocked) {
				VanillaPixelGui.drawRaisedCard(graphics, cx, cy, cardW, cardH,
						0xFFD7D3C4, 0xFFF2EEDF, 0xFF7D745C);
			} else {
				VanillaPixelGui.drawRecessedBox(graphics, cx, cy, cardW, cardH, 0xFFA2A2A2);
			}

			String tag = switch (tier) {
				case 4 -> "4阶·领域";
				case 6 -> "6阶·权柄";
				case 9 -> "9阶·半神";
				default -> "第 " + tier + " 阶";
			};
			int tagColor = unlocked ? (milestone ? 0xFF8C5200 : 0xFF4A4A4A) : 0xFF666666;
			graphics.drawString(this.font, tag, cx + 5, cy + 5, tagColor, false);

			String stateStr = unlocked ? "已觉醒" : "未解锁";
			int stW = this.font.width(stateStr);
			graphics.drawString(this.font, stateStr, cx + cardW - 5 - stW, cy + 5,
					unlocked ? 0xFF287A24 : 0xFF6E6E6E, false);

			String sName = "【" + route.skillName(tier) + "】";
			graphics.drawString(this.font, sName, cx + 5, cy + 19,
					unlocked ? (milestone ? 0xFF5A2E00 : VanillaPixelGui.TEXT_DARK) : 0xFF585858, false);
		}

		// 底部路径特色说明框
		int descY = gridTop + 3 * (cardH + 4) + 2;
		VanillaPixelGui.drawRecessedBox(graphics, left + 12, descY, PANEL_W - 24, 28, 0xFFB4B4B4);
		List<FormattedCharSequence> lines = this.font.split(Component.literal(route.summaryZh()), PANEL_W - 34);
		int ly = descY + 4;
		for (int i = 0; i < Math.min(2, lines.size()); i++) {
			graphics.drawString(this.font, lines.get(i), left + 17, ly, VanillaPixelGui.TEXT_DARK, false);
			ly += 10;
		}

		VanillaPixelGui.drawPixelDivider(graphics, left + 10, top + PANEL_H - 32, PANEL_W - 20);
		super.render(graphics, mouseX, mouseY, partialTick);
	}

	private void drawActiveBanner(GuiGraphics g, int x, int y, int w, String key, String name, boolean unlocked, String req) {
		if (unlocked) {
			VanillaPixelGui.drawRaisedCard(g, x, y, w, 24, 0xFFC8DCE6, 0xFF9CE8FF, 0xFF1F546E);
			g.drawString(this.font, key, x + 5, y + 3, 0xFF104868, false);
			g.drawString(this.font, "【" + name + "】", x + 5, y + 13, 0xFF202020, false);
		} else {
			VanillaPixelGui.drawRecessedBox(g, x, y, w, 24, 0xFF9E9E9E);
			g.drawString(this.font, key + " (" + req + ")", x + 5, y + 3, 0xFF555555, false);
			g.drawString(this.font, "【" + name + "】", x + 5, y + 13, 0xFF606060, false);
		}
	}

	private static String grayResistanceText(int lv) {
		if (lv >= 9) {
			return "灰界抗性：常规污染与招怪全免 · 边界侵蚀 -2 级且免失明（半神位格）";
		}
		if (lv >= 6) {
			return "灰界抗性：神道规则护体，全免灰界污染、寒潮与人类气息招怪";
		}
		if (lv >= 4) {
			return "灰界抗性：污染 -2 级且免寒潮失明；展开四阶领域期间全免污染与招怪";
		}
		return "灰界抗性：污染 -1 级（领地内免基础污染；仍会散发气息招怪，4阶领域起隔绝）";
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
