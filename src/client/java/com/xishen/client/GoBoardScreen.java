package com.xishen.client;

import com.xishen.path.GoPuzzles;
import com.xishen.path.PathNetworking;
import com.xishen.path.PathValues;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/**
 * 弈神道 7×7 围棋吃子残局界面（原版 Minecraft 像素风：倒角石板窗口 + 凹陷木纹像素棋盘 + 像素棋子）。
 */
public class GoBoardScreen extends Screen {
	private static final int PANEL_W = 248;
	private static final int PANEL_H = 268;
	private static final int CELL = 24;
	private static final int BOARD_SPAN = CELL * (GoPuzzles.SIZE - 1);

	private final BlockPos boardPos;
	private int puzzleIndex;
	private int[][] board;
	private boolean solved;
	private boolean movedWrong;
	private Component statusText;
	private int statusColor = VanillaPixelGui.TEXT_DARK;

	public GoBoardScreen(BlockPos boardPos, int initialPuzzleId) {
		super(Component.translatable("gui.xishen.go.title"));
		this.boardPos = boardPos;
		loadPuzzle(initialPuzzleId);
	}

	private void loadPuzzle(int id) {
		int size = GoPuzzles.ALL.size();
		this.puzzleIndex = ((id % size) + size) % size;
		GoPuzzles.Puzzle puzzle = GoPuzzles.ALL.get(this.puzzleIndex);
		this.board = puzzle.createBoard();
		this.solved = false;
		this.movedWrong = false;
		this.statusText = Component.literal(puzzle.hint());
		this.statusColor = VanillaPixelGui.TEXT_DARK;
	}

	@Override
	protected void init() {
		int left = (this.width - PANEL_W) / 2;
		int top = (this.height - PANEL_H) / 2;
		int btnY = top + PANEL_H - 27;

		this.addRenderableWidget(Button.builder(Component.translatable("gui.xishen.go.reset"), button ->
				loadPuzzle(this.puzzleIndex)).bounds(left + 14, btnY, 64, 18).build());

		this.addRenderableWidget(Button.builder(Component.translatable("gui.xishen.go.next"), button ->
				loadPuzzle(this.puzzleIndex + 1)).bounds(left + 92, btnY, 64, 18).build());

		this.addRenderableWidget(Button.builder(Component.translatable("gui.done"), button ->
				this.onClose()).bounds(left + PANEL_W - 78, btnY, 64, 18).build());
	}

	private int boardOriginX() {
		return (this.width - BOARD_SPAN) / 2;
	}

	private int boardOriginY() {
		return (this.height - PANEL_H) / 2 + 52;
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (button == 0 && !this.solved && !this.movedWrong) {
			int ox = boardOriginX();
			int oy = boardOriginY();
			int c = (int) Math.round((mouseX - ox) / (double) CELL);
			int r = (int) Math.round((mouseY - oy) / (double) CELL);
			if (r >= 0 && r < GoPuzzles.SIZE && c >= 0 && c < GoPuzzles.SIZE) {
				double gx = ox + c * CELL;
				double gy = oy + r * CELL;
				if (Math.hypot(mouseX - gx, mouseY - gy) <= CELL * 0.45) {
					attemptMove(r, c);
					return true;
				}
			}
		}
		return super.mouseClicked(mouseX, mouseY, button);
	}

	private void attemptMove(int r, int c) {
		GoPuzzles.MoveResult res = GoPuzzles.playBlack(this.board, r, c);
		var player = Minecraft.getInstance().player;
		if (!res.legal()) {
			this.statusText = Component.translatable(res.messageKey());
			this.statusColor = 0xFF9E1E1E;
			if (player != null) {
				player.playSound(SoundEvents.WOOD_HIT, 0.5F, 0.7F);
			}
			return;
		}
		if (player != null) {
			player.playSound(SoundEvents.STONE_PLACE, 0.8F, 1.35F);
		}
		if (res.captured() > 0) {
			this.solved = true;
			this.statusText = Component.translatable("gui.xishen.go.solved",
					res.captured(), PathValues.YIX_PER_GO_PUZZLE);
			this.statusColor = 0xFF1F6E24;
			if (player != null) {
				player.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.7F, 1.25F);
			}
			ClientPlayNetworking.send(new PathNetworking.SolveGoPuzzle(this.boardPos, this.puzzleIndex, r, c));
		} else {
			this.movedWrong = true;
			this.statusText = Component.translatable("gui.xishen.go.no_capture");
			this.statusColor = 0xFF9A4E00;
		}
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.renderBackground(graphics, mouseX, mouseY, partialTick);

		int left = (this.width - PANEL_W) / 2;
		int top = (this.height - PANEL_H) / 2;
		GoPuzzles.Puzzle puzzle = GoPuzzles.ALL.get(this.puzzleIndex);

		// 原版像素倒角灰底窗口
		VanillaPixelGui.drawVanillaWindow(graphics, left, top, PANEL_W, PANEL_H);

		// 标题与副标题（原版深灰无阴影字）
		Component header = Component.translatable("gui.xishen.go.header",
				this.puzzleIndex + 1, GoPuzzles.ALL.size(), puzzle.title());
		graphics.drawString(this.font, header, left + (PANEL_W - this.font.width(header)) / 2,
				top + 8, VanillaPixelGui.TEXT_DARK, false);
		Component turn = Component.translatable("gui.xishen.go.turn");
		graphics.drawString(this.font, turn, left + (PANEL_W - this.font.width(turn)) / 2,
				top + 20, VanillaPixelGui.TEXT_MUTED, false);

		// 凹陷木纹像素棋盘
		int ox = boardOriginX();
		int oy = boardOriginY();
		int pad = 16;
		int bx = ox - pad;
		int by = oy - pad;
		int bw = BOARD_SPAN + pad * 2;
		int bh = BOARD_SPAN + pad * 2;

		VanillaPixelGui.drawRecessedBox(graphics, bx - 3, by - 3, bw + 6, bh + 6, 0xFF6B4720);
		VanillaPixelGui.drawRaisedCard(graphics, bx, by, bw, bh, 0xFFC99B59, 0xFFE0B87A, 0xFF8C6230);

		// 像素木纹横条（每 4px 微调木色，呈现 MC 橡木像素质感）
		for (int py = by + 2; py < by + bh - 2; py += 4) {
			graphics.fill(bx + 2, py, bx + bw - 2, py + 2, ((py / 4) % 2 == 0) ? 0x18FFFFFF : 0x16000000);
		}

		// 7x7 像素网格线
		for (int i = 0; i < GoPuzzles.SIZE; i++) {
			int x = ox + i * CELL;
			int y = oy + i * CELL;
			graphics.fill(x, oy, x + 1, oy + BOARD_SPAN + 1, 0xFF3A2410);
			graphics.fill(ox, y, ox + BOARD_SPAN + 1, y + 1, 0xFF3A2410);
		}
		// 星位（3×3 像素点）
		int[][] stars = { { 1, 1 }, { 1, 5 }, { 3, 3 }, { 5, 1 }, { 5, 5 } };
		for (int[] s : stars) {
			int sx = ox + s[1] * CELL;
			int sy = oy + s[0] * CELL;
			graphics.fill(sx - 1, sy - 1, sx + 2, sy + 2, 0xFF28180A);
		}

		// 绘制像素棋子
		for (int r = 0; r < GoPuzzles.SIZE; r++) {
			for (int c = 0; c < GoPuzzles.SIZE; c++) {
				int cell = this.board[r][c];
				if (cell != GoPuzzles.EMPTY) {
					drawPixelStone(graphics, ox + c * CELL, oy + r * CELL, cell == GoPuzzles.BLACK, false);
				}
			}
		}

		// 悬停落子像素虚影
		if (!this.solved && !this.movedWrong) {
			int hc = (int) Math.round((mouseX - ox) / (double) CELL);
			int hr = (int) Math.round((mouseY - oy) / (double) CELL);
			if (hr >= 0 && hr < GoPuzzles.SIZE && hc >= 0 && hc < GoPuzzles.SIZE && this.board[hr][hc] == GoPuzzles.EMPTY) {
				double gx = ox + hc * CELL;
				double gy = oy + hr * CELL;
				if (Math.hypot(mouseX - gx, mouseY - gy) <= CELL * 0.45) {
					drawPixelStone(graphics, (int) gx, (int) gy, true, true);
				}
			}
		}

		// 底部状态文字（无阴影原版风格）
		int sw = this.font.width(this.statusText);
		graphics.drawString(this.font, this.statusText, left + (PANEL_W - sw) / 2,
				by + bh + 9, this.statusColor, false);

		VanillaPixelGui.drawPixelDivider(graphics, left + 10, top + PANEL_H - 33, PANEL_W - 20);
		super.render(graphics, mouseX, mouseY, partialTick);
	}

	/** 2×2 颗粒感的像素棋子（贴合 MC 原版像素风） */
	private static void drawPixelStone(GuiGraphics graphics, int cx, int cy, boolean black, boolean ghost) {
		int border = ghost ? 0x66141418 : (black ? 0xFF101014 : 0xFF8C877C);
		int body = ghost ? 0x77262630 : (black ? 0xFF262630 : 0xFFF0EDE2);
		int shade = ghost ? 0x55181820 : (black ? 0xFF1A1A22 : 0xFFD0CBBF);
		int glint = ghost ? 0x66585868 : (black ? 0xFF56566A : 0xFFFFFFFF);
		// 粗像素八角轮廓（半径 8px，2px 阶梯）
		graphics.fill(cx - 4, cy - 8, cx + 5, cy + 9, border);
		graphics.fill(cx - 8, cy - 4, cx + 9, cy + 5, border);
		graphics.fill(cx - 6, cy - 6, cx + 7, cy + 7, border);
		// 主体
		graphics.fill(cx - 4, cy - 6, cx + 5, cy + 7, body);
		graphics.fill(cx - 6, cy - 4, cx + 7, cy + 5, body);
		// 右下像素暗面
		graphics.fill(cx + 2, cy + 2, cx + 5, cy + 5, shade);
		graphics.fill(cx - 2, cy + 4, cx + 4, cy + 6, shade);
		// 左上 2×2 像素高光点
		graphics.fill(cx - 4, cy - 4, cx - 2, cy - 2, glint);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
