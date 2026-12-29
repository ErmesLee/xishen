package com.xishen.client;

import com.xishen.path.PathAttachments;
import com.xishen.path.PathData;
import com.xishen.path.PathRoute;
import com.xishen.path.PathType;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;

/**
 * 原版 Minecraft 像素风神道技能 HUD（左下角极简三槽：[R] 秘技 / [V] 领域 / [G] 权柄）。
 * 仅在玩家已觉醒唯一主修神道时显示，完全不遮挡原版快捷栏与血条。
 */
public final class PathHudOverlay {
	private PathHudOverlay() {
	}

	private static int secretCd = 0;
	private static int domainCd = 0;
	private static int ultimateCd = 0;
	private static int activeDomainTicks = 0;

	public static void syncFromServer(int c0, int c1, int c2, int domTicks) {
		secretCd = Math.max(0, c0);
		domainCd = Math.max(0, c1);
		ultimateCd = Math.max(0, c2);
		activeDomainTicks = Math.max(0, domTicks);
	}

	public static void clientTick() {
		if (secretCd > 0) secretCd--;
		if (domainCd > 0) domainCd--;
		if (ultimateCd > 0) ultimateCd--;
		if (activeDomainTicks > 0) activeDomainTicks--;
	}

	public static void render(GuiGraphics g, DeltaTracker deltaTracker) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.options.hideGui || mc.player == null || mc.player.isSpectator()) {
			return;
		}
		Player player = mc.player;
		PathData data = player.getAttachedOrCreate(PathAttachments.PATH_DATA);
		if (!data.hasChosenPath()) {
			return;
		}
		PathType path = data.chosenPath();
		PathRoute route = data.chosenRoute();
		int lv = data.chosenLevel();
		if (path == null || route == null || lv <= 0) {
			return;
		}

		int screenH = mc.getWindow().getGuiScaledHeight();
		int x = 8;
		int y = screenH - 42;

		// 紧凑像素头标：神道·路径 Lv.X
		String label = path.zhName() + "·" + route.zhName() + " " + lv + "阶";
		g.drawString(mc.font, label, x, y - 10, lv >= 9 ? 0xFFFFD84D : 0xFFEFE6C8, true);

		// 三个 24×24 原版像素技能槽
		drawSlot(g, mc, x, y, "R", "秘", lv >= 1, secretCd, 170, false);
		drawSlot(g, mc, x + 28, y, "V", "域", lv >= 4, domainCd, 600, activeDomainTicks > 0);
		drawSlot(g, mc, x + 56, y, "G", "权", lv >= 6, ultimateCd, 780, false);

		// 若四阶领域正在展开，在槽位下方画出一条亮紫像素倒计时条
		if (activeDomainTicks > 0) {
			double ratio = Math.min(1.0, activeDomainTicks / (lv >= 9 ? 300.0 : (lv >= 7 ? 240.0 : 200.0)));
			VanillaPixelGui.drawPixelBar(g, x, y + 26, 80, ratio, 0xFFB040E0, 0xFFE89CFF);
		}
	}

	private static void drawSlot(GuiGraphics g, Minecraft mc, int x, int y, String key, String tag,
			boolean unlocked, int cdTicks, int maxCdTicks, boolean activeHighlight) {
		int size = 24;
		if (!unlocked) {
			VanillaPixelGui.drawRecessedBox(g, x, y, size, size, 0xFF555555);
			g.drawCenteredString(mc.font, key, x + size / 2, y + 3, 0xFF888888);
			g.drawCenteredString(mc.font, "锁", x + size / 2, y + 13, 0xFF777777);
			return;
		}

		if (activeHighlight) {
			VanillaPixelGui.drawRaisedCard(g, x, y, size, size, 0xFF441A5C, 0xFFE094FF, 0xFF280B3A);
		} else if (cdTicks == 0) {
			VanillaPixelGui.drawRaisedCard(g, x, y, size, size, 0xFF7A6842, 0xFFFFE57A, 0xFF4A3408);
		} else {
			VanillaPixelGui.drawRecessedBox(g, x, y, size, size, 0xFF686868);
		}

		// 冷却像素暗幕遮罩
		if (cdTicks > 0) {
			double frac = Math.min(1.0, cdTicks / (double) Math.max(1, maxCdTicks));
			int coverH = Math.max(2, (int) Math.round((size - 2) * frac));
			g.fill(x + 1, y + size - 1 - coverH, x + size - 1, y + size - 1, 0xAA181818);
		}

		g.drawString(mc.font, key, x + 3, y + 2, cdTicks == 0 ? 0xFFFFE57A : 0xFFCCCCCC, true);
		if (cdTicks > 0) {
			String sec = String.valueOf((cdTicks + 19) / 20);
			g.drawCenteredString(mc.font, sec, x + size / 2 + 1, y + 12, 0xFFFFFFFF);
		} else {
			g.drawCenteredString(mc.font, tag, x + size / 2 + 1, y + 12, activeHighlight ? 0xFFFFB8FF : 0xFFFFFFFF);
		}
	}
}
