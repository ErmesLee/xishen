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
 * 「神道星邀请」选择界面。
 *
 * <p>当未觉醒玩家任意职业熟练度达到 100 时弹出：
 * <ul>
 *   <li><b>接受邀请</b>：永久绑定为唯一主修神道并进入第 1 阶</li>
 *   <li><b>拒绝邀请</b>：直接扣除 {@link PathValues#DECLINE_INVITE_PENALTY}(50) 点熟练度，之后需重新积累</li>
 *   <li>按 ESC 仅关闭界面，不视为拒绝，之后可从神道面板点击「响应」重新打开</li>
 * </ul>
 */
public class PathInviteScreen extends Screen {
	private static final int CARD_W = 276;
	private static final int CARD_H = 184;

	private final PathType pathType;

	public PathInviteScreen(PathType pathType) {
		super(Component.translatable("gui.xishen.invite.title"));
		this.pathType = pathType;
	}

	@Override
	protected void init() {
		int left = (this.width - CARD_W) / 2;
		int top = (this.height - CARD_H) / 2;
		int btnY = top + CARD_H - 30;
		int btnW = 114;

		this.addRenderableWidget(Button.builder(
				Component.translatable("gui.xishen.invite.accept"),
				button -> {
					ClientPlayNetworking.send(new PathNetworking.InviteDecision(this.pathType.id(), true));
					this.onClose();
				}).bounds(left + 18, btnY, btnW, 20).build());

		this.addRenderableWidget(Button.builder(
				Component.translatable("gui.xishen.invite.decline", PathValues.DECLINE_INVITE_PENALTY),
				button -> {
					ClientPlayNetworking.send(new PathNetworking.InviteDecision(this.pathType.id(), false));
					this.onClose();
				}).bounds(left + CARD_W - 18 - btnW, btnY, btnW, 20).build());
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.renderBackground(graphics, mouseX, mouseY, partialTick);

		int left = (this.width - CARD_W) / 2;
		int top = (this.height - CARD_H) / 2;
		int accent = 0xFF000000 | this.pathType.color();
		int accentDark = 0xFF000000 | darken(this.pathType.color(), 0.45F);

		// 深空卡片底与星辉边框
		graphics.fill(left - 2, top - 2, left + CARD_W + 2, top + CARD_H + 2, 0x80000000 | this.pathType.color());
		graphics.fill(left, top, left + CARD_W, top + CARD_H, 0xEC0E1018);
		graphics.fill(left, top, left + CARD_W, top + 1, accent);
		graphics.fill(left, top + CARD_H - 1, left + CARD_W, top + CARD_H, accent);
		graphics.fill(left, top, left + 1, top + CARD_H, accent);
		graphics.fill(left + CARD_W - 1, top, left + CARD_W, top + CARD_H, accent);

		// 标题
		graphics.drawCenteredString(this.font, this.title, this.width / 2, top + 11, 0xFFD966);

		// 中央神道徽章
		int badgeSize = 32;
		int bx = this.width / 2 - badgeSize / 2;
		int by = top + 27;
		graphics.fill(bx - 1, by - 1, bx + badgeSize + 1, by + badgeSize + 1, 0xFFE8C868);
		graphics.fill(bx, by, bx + badgeSize, by + badgeSize, accent);
		graphics.fill(bx + 2, by + 2, bx + badgeSize - 2, by + badgeSize - 2, accentDark);
		graphics.pose().pushPose();
		graphics.pose().translate(this.width / 2.0F, by + 9.0F, 0.0F);
		graphics.pose().scale(1.6F, 1.6F, 1.0F);
		graphics.drawCenteredString(this.font, this.pathType.zhName(), 0, 0, 0xFFFFFF);
		graphics.pose().popPose();

		// 神道名称
		Component pathName = Component.translatable(this.pathType.translationKey());
		graphics.drawCenteredString(this.font, pathName, this.width / 2, by + badgeSize + 6, 0xFFFFFF);

		// 邀请正文与警告说明（自动换行居中）
		int textY = by + badgeSize + 22;
		int maxTextW = CARD_W - 32;
		textY = drawWrappedCentered(graphics,
				Component.translatable("gui.xishen.invite.desc", pathName),
				textY, maxTextW, 0xD8E0F0);
		textY += 4;
		textY = drawWrappedCentered(graphics,
				Component.translatable("gui.xishen.invite.unique_note"),
				textY, maxTextW, 0xE6C778);
		textY += 4;
		drawWrappedCentered(graphics,
				Component.translatable("gui.xishen.invite.decline_note", PathValues.DECLINE_INVITE_PENALTY),
				textY, maxTextW, 0x9AA0AE);

		super.render(graphics, mouseX, mouseY, partialTick);
	}

	private int drawWrappedCentered(GuiGraphics graphics, Component text, int startY, int maxWidth, int color) {
		List<FormattedCharSequence> lines = this.font.split(text, maxWidth);
		int y = startY;
		for (FormattedCharSequence line : lines) {
			graphics.drawCenteredString(this.font, line, this.width / 2, y, color);
			y += 10;
		}
		return y;
	}

	private static int darken(int color, float factor) {
		int r = (int) (((color >> 16) & 0xFF) * factor);
		int g = (int) (((color >> 8) & 0xFF) * factor);
		int b = (int) ((color & 0xFF) * factor);
		return (r << 16) | (g << 8) | b;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
