package com.xishen.client;

import com.xishen.entity.ApocalypseSpec;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.world.BossEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 六大灭世灾厄 & 灰界交汇专属原版像素风自定义 Boss 血条渲染器：
 *
 * <ul>
 *   <li>六尊灭世各具独立原版像素纹饰框、13×13 专属左右纹章（红纸伞/溟灯/骨翼/血肉佛莲/百兽瞳/风暴眼）、双层顺滑扣血残影条、动态扫光与 50% 二阶段菱形节点</li>
 *   <li>底部实时切换十六字原著注词与「正在施放灭世技」高光预警横幅</li>
 *   <li>灰界交汇同步配有极简灰雾像素稳定度条；原版末影龙/凋灵等 Boss 条保持原样兼容不遮挡</li>
 * </ul>
 */
public final class ApocalypseBossBarRenderer {
	private ApocalypseBossBarRenderer() {
	}

	private static final Map<UUID, Float> TRAILING_HP = new HashMap<>();
	private static long lastFrameMs = 0L;

	public enum BarKind {
		NONE, APOCALYPSE, CONVERGENCE
	}

	private record ParsedApoc(ApocalypseSpec spec, boolean phaseTwo, String castingSkill) {
	}

	private record Theme(
			int outerFrame,
			int trimFrame,
			int cornerAccent,
			int barMain,
			int barLight,
			int barDark,
			int titleColor,
			int subtitleColor,
			int badgeBg) {
	}

	private static Theme themeFor(ApocalypseSpec spec) {
		return switch (spec) {
			case CHAO -> new Theme(0xFF14060A, 0xFF8C182A, 0xFFF4C852, 0xFFD81E36, 0xFFFF6E80, 0xFF7A0D1C, 0xFFFF6678, 0xFFE8B4BA, 0xFF5E0E1A);
			case JI -> new Theme(0xFF061118, 0xFF18627E, 0xFF7EF6FF, 0xFF1FAAD8, 0xFF8CF8FF, 0xFF0E536E, 0xFF78F0FF, 0xFFB8E6EE, 0xFF0D3A4E);
			case XI -> new Theme(0xFF141418, 0xFF8C887E, 0xFF9EE6FF, 0xFFD6D2C6, 0xFFF8F6EE, 0xFF78746A, 0xFFF0ECE0, 0xFFC8D6DE, 0xFF3E3D38);
			case ZHUO -> new Theme(0xFF16080C, 0xFF8C2434, 0xFFF6CC54, 0xFF5AC054, 0xFF9AF288, 0xFF2B682A, 0xFFF6D262, 0xFFD2E2C4, 0xFF4C141E);
			case WANG -> new Theme(0xFF140B1C, 0xFF7C32A2, 0xFFF498FF, 0xFFB844E8, 0xFFF09CFF, 0xFF601B80, 0xFFE890FF, 0xFFDDC4E6, 0xFF421856);
			case SI -> new Theme(0xFF0A0C16, 0xFF4B547E, 0xFFE4ECFF, 0xFF6B79CC, 0xFFC8D6FF, 0xFF323A70, 0xFFDCE6FF, 0xFFC0C8DE, 0xFF222844);
		};
	}

	public static BarKind classify(BossEvent event) {
		String raw = event.getName().getString();
		if (parseApocalypse(raw) != null) {
			return BarKind.APOCALYPSE;
		}
		if (raw.startsWith("灰界交汇 · ")) {
			return BarKind.CONVERGENCE;
		}
		return BarKind.NONE;
	}

	public static boolean hasAnyCustomBar(Iterable<LerpingBossEvent> events) {
		for (LerpingBossEvent e : events) {
			if (classify(e) != BarKind.NONE) {
				return true;
			}
		}
		return false;
	}

	public static void tickFrame() {
		long now = System.currentTimeMillis();
		if (lastFrameMs == 0L) {
			lastFrameMs = now;
		}
		lastFrameMs = now;
	}

	public static void cleanupUnused(Iterable<LerpingBossEvent> activeEvents) {
		if (TRAILING_HP.size() > 16) {
			Map<UUID, Float> keep = new HashMap<>();
			for (LerpingBossEvent e : activeEvents) {
				Float v = TRAILING_HP.get(e.getId());
				if (v != null) {
					keep.put(e.getId(), v);
				}
			}
			TRAILING_HP.clear();
			TRAILING_HP.putAll(keep);
		}
	}

	private static ParsedApoc parseApocalypse(String raw) {
		if (raw == null || (!raw.startsWith("【灭世 · ") && !raw.startsWith("【灭世解放 · "))) {
			return null;
		}
		boolean phase2 = raw.startsWith("【灭世解放 · ");
		int close = raw.indexOf('】');
		if (close <= 0) {
			return null;
		}
		int dot = raw.indexOf("· ");
		if (dot < 0 || dot + 2 >= close) {
			return null;
		}
		String zhName = raw.substring(dot + 2, close).trim();
		ApocalypseSpec matched = null;
		for (ApocalypseSpec s : ApocalypseSpec.ALL) {
			if (s.zhName.equals(zhName)) {
				matched = s;
				break;
			}
		}
		if (matched == null) {
			return null;
		}
		String rest = raw.substring(close + 1).trim();
		String castingSkill = null;
		if (rest.startsWith("◆")) {
			castingSkill = rest.substring(1).trim();
		}
		return new ParsedApoc(matched, phase2, castingSkill);
	}

	/**
	 * 渲染单条六大灭世灾厄自定义像素风 Boss 血条，返回占用的总垂直像素高度。
	 */
	public static int renderApocalypseBar(GuiGraphics g, Minecraft mc, LerpingBossEvent event, int centerX, int topY) {
		ParsedApoc parsed = parseApocalypse(event.getName().getString());
		if (parsed == null) {
			return 0;
		}
		Font font = mc.font;
		ApocalypseSpec spec = parsed.spec();
		Theme theme = themeFor(spec);
		float hp = Math.max(0.0F, Math.min(1.0F, event.getProgress()));
		boolean phase2 = parsed.phaseTwo() || hp <= 0.50F;

		// 顺滑扣血白色残影
		float trail = TRAILING_HP.getOrDefault(event.getId(), hp);
		if (trail < hp) {
			trail = hp;
		} else if (trail > hp) {
			trail = Math.max(hp, trail - 0.0045F);
		}
		TRAILING_HP.put(event.getId(), trail);

		long ms = System.currentTimeMillis();
		double pulse = 0.5D + 0.5D * Math.sin(ms * 0.006D);

		int panelW = 252;
		int panelH = 38;
		int px = centerX - panelW / 2;
		int py = topY;

		// 1. 暗色切角半透明底板（保证极佳可读性与压迫感）
		g.fill(px + 3, py, px + panelW - 3, py + panelH, 0x9E0B0810);
		g.fill(px + 1, py + 2, px + panelW - 1, py + panelH - 2, 0x9E0B0810);
		// 顶部与底部 1px 细金/主题暗线
		int rimLine = phase2 ? blendColor(theme.trimFrame, theme.cornerAccent, (float) (0.35 + 0.45 * pulse)) : theme.trimFrame;
		g.fill(px + 4, py, px + panelW - 4, py + 1, rimLine);
		g.fill(px + 4, py + panelH - 1, px + panelW - 4, py + panelH, theme.outerFrame);

		// 2. 顶行：左徽章 [九阶灭世 / 灭世解放] · 中尊号 ◆ 嘲 灾 ◆ · 右百分比 + 阶段
		String badgeText = phase2 ? "灭世解放" : "九阶灭世";
		int badgeW = font.width(badgeText) + 8;
		int bx = px + 6;
		int by = py + 3;
		int badgeFill = phase2 ? blendColor(theme.badgeBg, theme.barMain, (float) (0.3 + 0.35 * pulse)) : theme.badgeBg;
		g.fill(bx, by, bx + badgeW, by + 10, badgeFill);
		g.fill(bx, by, bx + badgeW, by + 1, theme.cornerAccent);
		g.fill(bx, by + 9, bx + badgeW, by + 10, theme.outerFrame);
		g.drawString(font, badgeText, bx + 4, by + 1, phase2 ? 0xFFFFF0A8 : 0xFFEAEAEA, true);

		String spacedName = "◆ " + spec.zhName.charAt(0) + " " + spec.zhName.charAt(1) + " ◆";
		int titleW = font.width(spacedName);
		g.drawString(font, spacedName, centerX - titleW / 2, py + 4, theme.titleColor, true);

		int pct = Math.max(0, Math.min(100, Math.round(hp * 100.0F)));
		String rightText = pct + "% " + (phase2 ? "Ⅱ" : "Ⅰ");
		int rw = font.width(rightText);
		g.drawString(font, rightText, px + panelW - 7 - rw, py + 4, phase2 ? theme.cornerAccent : 0xFFD4D4DC, true);

		// 3. 中行：主血条（212×10 内槽）+ 左右 13×13 像素纹章端帽
		int barOuterW = 212;
		int barOuterH = 12;
		int barX = centerX - barOuterW / 2;
		int barY = py + 15;

		// 二阶段呼吸发光外晕
		if (phase2) {
			int glowAlpha = (int) (75 + 85 * pulse);
			int glowCol = (glowAlpha << 24) | (theme.barMain & 0x00FFFFFF);
			g.fill(barX - 1, barY - 1, barX + barOuterW + 1, barY + barOuterH + 1, glowCol);
		}

		// 血条外雕花像素框
		g.fill(barX, barY, barX + barOuterW, barY + barOuterH, theme.outerFrame);
		g.fill(barX + 1, barY + 1, barX + barOuterW - 1, barY + 2, rimLine);
		g.fill(barX + 1, barY + barOuterH - 2, barX + barOuterW - 1, barY + barOuterH - 1, theme.trimFrame);
		g.fill(barX + 1, barY + 1, barX + 2, barY + barOuterH - 1, rimLine);
		g.fill(barX + barOuterW - 2, barY + 1, barX + barOuterW - 1, barY + barOuterH - 1, rimLine);

		// 血条内部凹槽
		int innerX = barX + 2;
		int innerY = barY + 2;
		int innerW = barOuterW - 4;
		int innerH = barOuterH - 4; // 8px
		g.fill(innerX, innerY, innerX + innerW, innerY + innerH, 0xFF14101A);
		g.fill(innerX, innerY, innerX + innerW, innerY + 1, 0xFF0A080E);

		// 扣血白色残影层
		int trailW = Math.round(innerW * trail);
		if (trailW > 0) {
			g.fill(innerX, innerY + 1, innerX + trailW, innerY + innerH - 1, 0xD8FFE8A0);
		}

		// 主血量三层像素色带（高光/主体/底影）
		int fillW = Math.round(innerW * hp);
		if (fillW > 0) {
			g.fill(innerX, innerY, innerX + fillW, innerY + 2, theme.barLight);
			g.fill(innerX, innerY + 2, innerX + fillW, innerY + 6, theme.barMain);
			g.fill(innerX, innerY + 6, innerX + fillW, innerY + innerH, theme.barDark);

			// 周期性顺滑高光扫过动画（每 3.4 秒扫过一次）
			float sweepPos = ((ms % 3400L) / 3400.0F) * (innerW + 40) - 20;
			int sx0 = Math.max(innerX, innerX + (int) sweepPos);
			int sx1 = Math.min(innerX + fillW, innerX + (int) sweepPos + 14);
			if (sx1 > sx0) {
				g.fill(sx0, innerY, sx1, innerY + innerH, 0x38FFFFFF);
			}
		}

		// 12 段细像素刻度线
		for (int i = 1; i < 12; i++) {
			int tx = innerX + (innerW * i) / 12;
			g.fill(tx, innerY, tx + 1, innerY + innerH, i == 6 ? 0x88000000 : 0x3A000000);
		}

		// 50% 二阶段菱形节点宝石（正中上下嵌钻）
		int midX = innerX + innerW / 2;
		int jewelCol = phase2 ? blendColor(0xFFFF3848, 0xFFFFFFFF, (float) pulse) : theme.cornerAccent;
		g.fill(midX - 2, barY - 1, midX + 3, barY + 2, theme.outerFrame);
		g.fill(midX - 1, barY - 1, midX + 2, barY + 1, jewelCol);
		g.fill(midX - 1, barY + barOuterH - 1, midX + 2, barY + barOuterH + 1, jewelCol);

		// 左右 13×13 灭世专属像素纹章
		drawEmblemCrest(g, barX - 14, barY - 1, spec, theme, phase2);
		drawEmblemCrest(g, barX + barOuterW + 1, barY - 1, spec, theme, phase2);

		// 4. 底行：十六字原著注词 或 实时「施放灭世技」高光横幅
		int footY = py + 29;
		String skill = parsed.castingSkill();
		if (skill != null && !skill.isEmpty()) {
			String banner = "» 施放灭世技：【" + skill + "】 «";
			int bw = Math.min(panelW - 14, (int) (font.width(banner) * 0.85F) + 14);
			int bgAlpha = (int) (130 + 60 * pulse);
			g.fill(centerX - bw / 2, footY - 1, centerX + bw / 2, footY + 8, (bgAlpha << 24) | (theme.badgeBg & 0x00FFFFFF));
			g.fill(centerX - bw / 2, footY - 1, centerX + bw / 2, footY, theme.cornerAccent);
			drawScaledCentered(g, font, banner, centerX, footY, 0.85F, 0xFFFFF2B0);
		} else {
			String epithet = "「" + spec.epithetZh + "」";
			drawScaledCentered(g, font, epithet, centerX, footY, 0.82F, theme.subtitleColor);
		}

		return panelH + 4;
	}

	/**
	 * 渲染灰界交汇专属像素风稳定度条，返回占用高度。
	 */
	public static int renderConvergenceBar(GuiGraphics g, Minecraft mc, LerpingBossEvent event, int centerX, int topY) {
		Font font = mc.font;
		String text = event.getName().getString();
		float progress = Math.max(0.0F, Math.min(1.0F, event.getProgress()));

		int fillMain;
		int fillLight;
		int trim;
		if (event.getColor() == BossEvent.BossBarColor.RED) {
			fillMain = 0xFFC8283C;
			fillLight = 0xFFFF6E7E;
			trim = 0xFF882230;
		} else if (event.getColor() == BossEvent.BossBarColor.YELLOW) {
			fillMain = 0xFFD4A238;
			fillLight = 0xFFFFDF84;
			trim = 0xFF7E6024;
		} else {
			fillMain = 0xFF8C96A4;
			fillLight = 0xFFD6DEE8;
			trim = 0xFF5A6270;
		}

		int panelW = 224;
		int panelH = 22;
		int px = centerX - panelW / 2;
		int py = topY;

		g.fill(px + 2, py, px + panelW - 2, py + panelH, 0x8E0D0E12);
		g.fill(px + 3, py, px + panelW - 3, py + 1, trim);

		drawScaledCentered(g, font, text, centerX, py + 2, 0.85F, 0xFFE6EAEE);

		int barW = 196;
		int barX = centerX - barW / 2;
		int barY = py + 12;
		g.fill(barX, barY, barX + barW, barY + 7, 0xFF0A0A0E);
		g.fill(barX + 1, barY + 1, barX + barW - 1, barY + 6, 0xFF1A1C22);

		int innerW = barW - 2;
		int fw = Math.round(innerW * progress);
		if (fw > 0) {
			g.fill(barX + 1, barY + 1, barX + 1 + fw, barY + 3, fillLight);
			g.fill(barX + 1, barY + 3, barX + 1 + fw, barY + 6, fillMain);
		}
		for (int i = 1; i < 10; i++) {
			int tx = barX + 1 + (innerW * i) / 10;
			g.fill(tx, barY + 1, tx + 1, barY + 6, 0x44000000);
		}
		// 左右小菱形裂隙端饰
		drawDiamond(g, barX - 4, barY + 3, fillLight);
		drawDiamond(g, barX + barW + 3, barY + 3, fillLight);

		return panelH + 4;
	}

	/** 13×13 像素六大灭世专属微缩纹章 */
	private static void drawEmblemCrest(GuiGraphics g, int x, int y, ApocalypseSpec spec, Theme t, boolean phase2) {
		g.fill(x + 1, y, x + 12, y + 13, t.outerFrame);
		g.fill(x, y + 1, x + 13, y + 12, t.outerFrame);
		g.fill(x + 1, y + 1, x + 12, y + 12, t.badgeBg);
		int edge = phase2 ? t.cornerAccent : t.trimFrame;
		g.fill(x + 2, y + 1, x + 11, y + 2, edge);
		g.fill(x + 2, y + 11, x + 11, y + 12, edge);
		g.fill(x + 1, y + 2, x + 2, y + 11, edge);
		g.fill(x + 11, y + 2, x + 12, y + 11, edge);

		switch (spec) {
			case CHAO -> {
				// 红纸伞 + 猩红竖瞳
				g.fill(x + 3, y + 4, x + 10, y + 6, 0xFFFF2440);
				g.fill(x + 4, y + 3, x + 9, y + 4, 0xFFF4C852);
				g.fill(x + 6, y + 6, x + 7, y + 10, 0xFFE6B85C);
			}
			case JI -> {
				// 深海发光溟灯
				g.fill(x + 5, y + 3, x + 8, y + 4, 0xFF7CF4FF);
				g.fill(x + 4, y + 4, x + 9, y + 9, 0xFF28BCE6);
				g.fill(x + 5, y + 5, x + 8, y + 8, 0xFFD8FEFF);
				g.fill(x + 6, y + 9, x + 7, y + 10, 0xFF7CF4FF);
			}
			case XI -> {
				// 苍白骨翼 + 风洞瞳
				g.fill(x + 3, y + 4, x + 5, y + 8, 0xFFECE8DC);
				g.fill(x + 8, y + 4, x + 10, y + 8, 0xFFECE8DC);
				g.fill(x + 5, y + 5, x + 8, y + 8, 0xFF8CE0FF);
				g.fill(x + 6, y + 6, x + 7, y + 7, 0xFF141820);
			}
			case ZHUO -> {
				// 金光佛环 + 血肉莲心
				g.fill(x + 4, y + 3, x + 9, y + 4, 0xFFF6CC54);
				g.fill(x + 3, y + 5, x + 10, y + 8, 0xFFD8283C);
				g.fill(x + 5, y + 5, x + 8, y + 8, 0xFF82F088);
				g.fill(x + 5, y + 9, x + 8, y + 10, 0xFFF6CC54);
			}
			case WANG -> {
				// 密集多色兽瞳簇
				g.fill(x + 3, y + 4, x + 5, y + 6, 0xFFF46EFF);
				g.fill(x + 8, y + 4, x + 10, y + 6, 0xFFFFD84A);
				g.fill(x + 5, y + 7, x + 8, y + 9, 0xFFFF4662);
				g.fill(x + 6, y + 5, x + 7, y + 6, 0xFF84F6DC);
			}
			case SI -> {
				// 风暴空洞双瞳
				g.fill(x + 3, y + 3, x + 10, y + 10, 0xFF1C2034);
				g.fill(x + 4, y + 5, x + 6, y + 8, 0xFFE6EEFF);
				g.fill(x + 7, y + 5, x + 9, y + 8, 0xFFE6EEFF);
			}
		}
	}

	private static void drawDiamond(GuiGraphics g, int cx, int cy, int color) {
		g.fill(cx, cy - 2, cx + 1, cy + 3, color);
		g.fill(cx - 1, cy - 1, cx + 2, cy + 2, color);
		g.fill(cx - 2, cy, cx + 3, cy + 1, color);
	}

	private static void drawScaledCentered(GuiGraphics g, Font font, String text, int centerX, int y, float scale, int color) {
		g.pose().pushPose();
		g.pose().translate(centerX, y, 0.0F);
		g.pose().scale(scale, scale, 1.0F);
		int w = font.width(text);
		g.drawString(font, text, -w / 2, 0, color, true);
		g.pose().popPose();
	}

	private static int blendColor(int c1, int c2, float t) {
		float clamped = Math.max(0.0F, Math.min(1.0F, t));
		int a = (int) (((c1 >>> 24) & 0xFF) * (1.0F - clamped) + ((c2 >>> 24) & 0xFF) * clamped);
		int r = (int) (((c1 >>> 16) & 0xFF) * (1.0F - clamped) + ((c2 >>> 16) & 0xFF) * clamped);
		int g = (int) (((c1 >>> 8) & 0xFF) * (1.0F - clamped) + ((c2 >>> 8) & 0xFF) * clamped);
		int b = (int) ((c1 & 0xFF) * (1.0F - clamped) + (c2 & 0xFF) * clamped);
		return (a << 24) | (r << 16) | (g << 8) | b;
	}
}
