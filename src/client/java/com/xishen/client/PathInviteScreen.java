package com.xishen.client;

import com.xishen.path.PathNetworking;
import com.xishen.path.PathRoute;
import com.xishen.path.PathType;
import com.xishen.path.PathValues;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/**
 * 「神道星邀请」原版 Minecraft 像素风选择窗口：
 * 展示本次随机抽中的原著细分路径（稀有路径金色标注）与代表阶位技能预览，
 * 玩家可选择接受绑定，或拒绝（-50 熟练度）重新积累刷星。
 */
public class PathInviteScreen extends Screen {
	private static final int CARD_W = 286;
	private static final int CARD_H = 232;

	private final PathType pathType;
	private final PathRoute rolledRoute;

	public PathInviteScreen(PathType pathType, PathRoute rolledRoute) {
		super(Component.translatable("gui.xishen.invite.title"));
		this.pathType = pathType;
		this.rolledRoute = (rolledRoute != null && rolledRoute.path() == pathType)
				? rolledRoute
				: PathRoute.defaultFor(pathType);
	}

	public PathInviteScreen(PathType pathType) {
		this(pathType, PathRoute.defaultFor(pathType));
	}

	@Override
	protected void init() {
		int left = (this.width - CARD_W) / 2;
		int top = (this.height - CARD_H) / 2;
		int btnY = top + CARD_H - 29;
		int btnW = 118;

		this.addRenderableWidget(Button.builder(
				Component.translatable("gui.xishen.invite.accept"),
				button -> {
					ClientPlayNetworking.send(new PathNetworking.InviteDecision(this.pathType.id(), true));
					this.onClose();
				}).bounds(left + 16, btnY, btnW, 20).build());

		this.addRenderableWidget(Button.builder(
				Component.translatable("gui.xishen.invite.decline", PathValues.DECLINE_INVITE_PENALTY),
				button -> {
					ClientPlayNetworking.send(new PathNetworking.InviteDecision(this.pathType.id(), false));
					this.onClose();
				}).bounds(left + CARD_W - 16 - btnW, btnY, btnW, 20).build());
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.renderBackground(graphics, mouseX, mouseY, partialTick);

		int left = (this.width - CARD_W) / 2;
		int top = (this.height - CARD_H) / 2;
		boolean rare = this.rolledRoute.isRare();

		VanillaPixelGui.drawVanillaWindow(graphics, left, top, CARD_W, CARD_H);

		// 顶部标题
		int tw = this.font.width(this.title);
		graphics.drawString(this.font, this.title, left + (CARD_W - tw) / 2, top + 8, VanillaPixelGui.TEXT_DARK, false);

		// 凹陷夜空星辉小画幅
		int skyX = left + 12;
		int skyY = top + 22;
		int skyW = CARD_W - 24;
		int skyH = 66;
		VanillaPixelGui.drawRecessedBox(graphics, skyX, skyY, skyW, skyH, rare ? 0xFF241428 : 0xFF1A1E2E);

		int[][] stars = {
				{ 14, 10 }, { 42, 32 }, { 68, 14 }, { 92, 48 },
				{ 168, 12 }, { 196, 36 }, { 224, 16 }, { 244, 48 }
		};
		for (int i = 0; i < stars.length; i++) {
			int sx = skyX + stars[i][0];
			int sy = skyY + stars[i][1];
			graphics.fill(sx, sy, sx + 2, sy + 2, (rare || i % 2 == 0) ? 0xFFFFE58A : 0xFFA8D4FF);
		}

		// 中央金色像素进度框 + 真实物品图标
		int frameSize = 30;
		int fx = left + (CARD_W - frameSize) / 2;
		int fy = skyY + 6;
		VanillaPixelGui.drawRaisedCard(graphics, fx, fy, frameSize, frameSize,
				VanillaPixelGui.GOLD_MID, VanillaPixelGui.GOLD_LIGHT, VanillaPixelGui.GOLD_OUTER);
		VanillaPixelGui.drawRecessedBox(graphics, fx + 3, fy + 3, frameSize - 6, frameSize - 6, 0xFF2B2438);
		graphics.renderItem(VanillaPixelGui.iconFor(this.pathType), fx + 7, fy + 7);

		// 神道名 + 抽到的原著路径名
		Component pathName = Component.translatable(this.pathType.translationKey());
		String routeBanner = pathName.getString() + " · " + this.rolledRoute.zhName()
				+ (rare ? " ★稀有★" : "");
		graphics.drawCenteredString(this.font, routeBanner, this.width / 2, skyY + 41,
				rare ? 0xFFFFD84D : 0xFFFFF0B0);

		// 代表阶位技能预览行
		String preview = "1阶【" + this.rolledRoute.skillName(1) + "】 · 4阶域【"
				+ this.rolledRoute.skillName(4) + "】 · 8阶【" + this.rolledRoute.skillName(8) + "】";
		graphics.drawCenteredString(this.font, preview, this.width / 2, skyY + 53, 0xFFAEDBFF);

		// 中部凹陷石板：路径简介
		int boxX = left + 12;
		int boxY = skyY + skyH + 6;
		int boxW = CARD_W - 24;
		int boxH = 44;
		VanillaPixelGui.drawRecessedBox(graphics, boxX, boxY, boxW, boxH, 0xFFB5B5B5);
		drawWrappedCentered(graphics, Component.literal(this.rolledRoute.summaryZh()),
				boxY + 5, boxW - 12, VanillaPixelGui.TEXT_DARK);

		// 下半区：唯一绑定 & 拒邀 -50 刷星说明
		int textY = boxY + boxH + 7;
		int maxTextW = CARD_W - 28;
		textY = drawWrappedCentered(graphics,
				Component.translatable("gui.xishen.invite.unique_note"),
				textY, maxTextW, 0xFF7A4E00);
		textY += 3;
		drawWrappedCentered(graphics,
				Component.translatable("gui.xishen.invite.decline_note", PathValues.DECLINE_INVITE_PENALTY),
				textY, maxTextW, VanillaPixelGui.TEXT_MUTED);

		VanillaPixelGui.drawPixelDivider(graphics, left + 10, top + CARD_H - 35, CARD_W - 20);
		super.render(graphics, mouseX, mouseY, partialTick);
	}

	private int drawWrappedCentered(GuiGraphics graphics, Component text, int startY, int maxWidth, int color) {
		List<FormattedCharSequence> lines = this.font.split(text, maxWidth);
		int y = startY;
		for (FormattedCharSequence line : lines) {
			int lw = this.font.width(line);
			graphics.drawString(this.font, line, (this.width - lw) / 2, y, color, false);
			y += 10;
		}
		return y;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
