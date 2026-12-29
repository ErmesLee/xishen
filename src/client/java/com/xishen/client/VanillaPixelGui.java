package com.xishen.client;

import com.xishen.block.XishenBlocks;
import com.xishen.item.XishenItems;
import com.xishen.path.PathType;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * 原版 Minecraft 像素风 GUI 绘制工具：
 * 严格遵循原版背包/工作台/进度界面的 3D 像素倒角灰框（#C6C6C6）、
 * 凹陷物品槽（#8B8B8B + #373737/#FFFFFF 内阴影）、金色挑战框与像素分段经验条风格。
 */
public final class VanillaPixelGui {
	public static final int PANEL_BG = 0xFFC6C6C6;
	public static final int BORDER_OUTER = 0xFF000000;
	public static final int BEVEL_LIGHT = 0xFFFFFFFF;
	public static final int BEVEL_DARK = 0xFF555555;
	public static final int SLOT_BG = 0xFF8B8B8B;
	public static final int SLOT_SHADOW = 0xFF373737;
	public static final int TEXT_DARK = 0xFF404040;
	public static final int TEXT_MUTED = 0xFF5E5E5E;
	public static final int GOLD_OUTER = 0xFF6B4C0E;
	public static final int GOLD_LIGHT = 0xFFFFE57A;
	public static final int GOLD_MID = 0xFFD9A326;
	public static final int GOLD_BG = 0xFFE3D8B8;
	public static final int INVITE_OUTER = 0xFF1F546E;
	public static final int INVITE_LIGHT = 0xFF9CE8FF;
	public static final int INVITE_BG = 0xFFC8DCE6;

	private VanillaPixelGui() {
	}

	/** 绘制经典原版 Minecraft 像素倒角窗口（带圆切角黑边 + 白亮边 + 深灰暗边 + #C6C6C6 底板） */
	public static void drawVanillaWindow(GuiGraphics g, int x, int y, int w, int h) {
		// 1) 切角黑色外框（模仿原版 demo_background / inventory 切角像素边）
		g.fill(x + 2, y, x + w - 2, y + 1, BORDER_OUTER);
		g.fill(x + 2, y + h - 1, x + w - 2, y + h, BORDER_OUTER);
		g.fill(x, y + 2, x + 1, y + h - 2, BORDER_OUTER);
		g.fill(x + w - 1, y + 2, x + w, y + h - 2, BORDER_OUTER);
		g.fill(x + 1, y + 1, x + 2, y + 2, BORDER_OUTER);
		g.fill(x + w - 2, y + 1, x + w - 1, y + 2, BORDER_OUTER);
		g.fill(x + 1, y + h - 2, x + 2, y + h - 1, BORDER_OUTER);
		g.fill(x + w - 2, y + h - 2, x + w - 1, y + h - 1, BORDER_OUTER);

		// 2) 主体石灰色底板
		g.fill(x + 1, y + 2, x + w - 1, y + h - 2, PANEL_BG);
		g.fill(x + 2, y + 1, x + w - 2, y + h - 1, PANEL_BG);

		// 3) 左上 2px 纯白高光倒角
		g.fill(x + 2, y + 1, x + w - 3, y + 3, BEVEL_LIGHT);
		g.fill(x + 1, y + 2, x + 3, y + h - 3, BEVEL_LIGHT);
		g.fill(x + 3, y + 3, x + 4, y + 4, BEVEL_LIGHT);

		// 4) 右下 2px 深灰阴影倒角
		g.fill(x + 3, y + h - 3, x + w - 2, y + h - 1, BEVEL_DARK);
		g.fill(x + w - 3, y + 3, x + w - 1, y + h - 2, BEVEL_DARK);
		g.fill(x + w - 4, y + h - 4, x + w - 3, y + h - 3, BEVEL_DARK);
	}

	/** 绘制原版凹陷槽位（标准 18×18 或任意尺寸的 MC 物品槽 / 凹陷内容区） */
	public static void drawRecessedBox(GuiGraphics g, int x, int y, int w, int h, int fillColor) {
		g.fill(x, y, x + w, y + h, fillColor);
		g.fill(x, y, x + w - 1, y + 1, SLOT_SHADOW);
		g.fill(x, y, x + 1, y + h - 1, SLOT_SHADOW);
		g.fill(x + 1, y + h - 1, x + w, y + h, BEVEL_LIGHT);
		g.fill(x + w - 1, y + 1, x + w, y + h, BEVEL_LIGHT);
	}

	/** 绘制原版凸起像素卡片（类似进度卡片或工具槽条目） */
	public static void drawRaisedCard(GuiGraphics g, int x, int y, int w, int h,
			int bg, int lightEdge, int darkEdge) {
		g.fill(x, y, x + w, y + h, bg);
		g.fill(x, y, x + w - 1, y + 1, lightEdge);
		g.fill(x, y, x + 1, y + h - 1, lightEdge);
		g.fill(x + 1, y + h - 1, x + w, y + h, darkEdge);
		g.fill(x + w - 1, y + 1, x + w, y + h, darkEdge);
	}

	/** 绘制原版经验条风格的分段像素进度条（高 5px，10 格像素刻度） */
	public static void drawPixelBar(GuiGraphics g, int x, int y, int w, double ratio, int fillMain, int fillLight) {
		int h = 5;
		// 凹槽外框
		g.fill(x, y, x + w, y + h, 0xFF2B2B2B);
		g.fill(x, y, x + w, y + 1, 0xFF1A1A1A);
		g.fill(x, y + h - 1, x + w, y + h, 0xFF707070);

		int innerW = w - 2;
		int filled = (int) Math.round(innerW * Math.max(0.0, Math.min(1.0, ratio)));
		if (filled > 0) {
			g.fill(x + 1, y + 1, x + 1 + filled, y + h - 1, fillMain);
			g.fill(x + 1, y + 1, x + 1 + filled, y + 2, fillLight);
		}
		// 像素刻度线（每 10% 一道细格线，贴近 MC 原版经验条）
		for (int i = 1; i < 10; i++) {
			int tx = x + 1 + (innerW * i) / 10;
			g.fill(tx, y + 1, tx + 1, y + h - 1, 0x44000000);
		}
	}

	/** 绘制经典原版水平像素分隔线（上暗下亮凹凸沟槽） */
	public static void drawPixelDivider(GuiGraphics g, int x, int y, int w) {
		g.fill(x, y, x + w, y + 1, BEVEL_DARK);
		g.fill(x, y + 1, x + w, y + 2, BEVEL_LIGHT);
	}

	/** 每条神道对应的真实原版/模组像素物品图标（在凹槽里渲染，替代单调色块） */
	public static ItemStack iconFor(PathType type) {
		return switch (type) {
			case SHU -> new ItemStack(XishenItems.CALLIGRAPHY_BRUSH);
			case YI -> new ItemStack(XishenItems.MEDICAL_BANDAGE);
			case BING -> new ItemStack(Items.IRON_SWORD);
			case HUANG -> new ItemStack(Items.WHEAT);
			case QING -> new ItemStack(XishenItems.FINISHED_PAINTING);
			case QIAO -> new ItemStack(Items.CRAFTING_TABLE);
			case YIX -> new ItemStack(XishenBlocks.GO_BOARD);
			case XI -> new ItemStack(XishenItems.OPERA_MASK);
			case OU -> new ItemStack(XishenItems.WOODEN_PUPPET);
			case WU -> new ItemStack(XishenItems.SHAMAN_BELL);
			case LI -> new ItemStack(Items.IRON_PICKAXE);
			case BU -> new ItemStack(XishenItems.DIVINATION_SHELL);
			case DAO -> new ItemStack(XishenItems.LOCKPICK);
			case CHANG -> new ItemStack(XishenItems.ALLURE_INCENSE);
		};
	}
}
