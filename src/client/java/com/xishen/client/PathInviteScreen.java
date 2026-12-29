package com.xishen.client;

import com.xishen.path.PathNetworking;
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
 * 采用经典倒角灰板窗口 + 凹陷夜空星辉画幅 + 金框神道像素图标 + 原版石质按钮。
 */
public class PathInviteScreen extends Screen {
	private static final int CARD_W = 266;
	private static final int CARD_H = 204;

	private final PathType pathType;

	public PathInviteScreen(PathType pathType) {
		super(Component.translatable("gui.xishen.invite.title"));
		this.pathType = pathType;
	}

	@Override
	protected void init() {
		int left = (this.width - CARD_W) / 2;
		int top = (this.height - CARD_H) / 2;
		int btnY = top + CARD_H - 29;
		int btnW = 108;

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

		// 原版像素倒角窗口
		VanillaPixelGui.drawVanillaWindow(graphics, left, top, CARD_W, CARD_H);

		// 顶部标题
		int tw = this.font.width(this.title);
		graphics.drawString(this.font, this.title, left + (CARD_W - tw) / 2, top + 8, VanillaPixelGui.TEXT_DARK, false);

		// 凹陷夜空星辉小画幅（类似原版进度/画作视口）
		int skyX = left + 12;
		int skyY = top + 22;
		int skyW = CARD_W - 24;
		int skyH = 58;
		VanillaPixelGui.drawRecessedBox(graphics, skyX, skyY, skyW, skyH, 0xFF1A1E2E);

		// 像素小星点
		int[][] stars = {
				{ 14, 10 }, { 38, 28 }, { 64, 14 }, { 88, 42 },
				{ 154, 12 }, { 182, 34 }, { 208, 16 }, { 226, 44 }
		};
		for (int i = 0; i < stars.length; i++) {
			int sx = skyX + stars[i][0];
			int sy = skyY + stars[i][1];
			graphics.fill(sx, sy, sx + 2, sy + 2, (i % 2 == 0) ? 0xFFFFE58A : 0xFFA8D4FF);
		}

		// 中央金色像素进度框 + 真实物品图标（2× 像素放大）
		int frameSize = 30;
		int fx = left + (CARD_W - frameSize) / 2;
		int fy = skyY + 7;
		VanillaPixelGui.drawRaisedCard(graphics, fx, fy, frameSize, frameSize,
				VanillaPixelGui.GOLD_MID, VanillaPixelGui.GOLD_LIGHT, VanillaPixelGui.GOLD_OUTER);
		VanillaPixelGui.drawRecessedBox(graphics, fx + 3, fy + 3, frameSize - 6, frameSize - 6, 0xFF2B2438);
		graphics.renderItem(VanillaPixelGui.iconFor(this.pathType), fx + 7, fy + 7);

		// 视口底部的神道名称（带微阴影白字）
		Component pathName = Component.translatable(this.pathType.translationKey());
		graphics.drawCenteredString(this.font, pathName, this.width / 2, skyY + 42, 0xFFFFE57A);

		// 下半区：经典原版石板深灰正文
		int textY = skyY + skyH + 10;
		int maxTextW = CARD_W - 28;
		textY = drawWrappedCentered(graphics,
				Component.translatable("gui.xishen.invite.desc", pathName),
				textY, maxTextW, VanillaPixelGui.TEXT_DARK);
		textY += 4;
		textY = drawWrappedCentered(graphics,
				Component.translatable("gui.xishen.invite.unique_note"),
				textY, maxTextW, 0xFF7A4E00);
		textY += 4;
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
