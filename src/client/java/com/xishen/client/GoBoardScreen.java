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
 * 弈神道 7×7 围棋吃子残局界面：真实计算气数与提子，黑先一手提掉白棋即可破局并获得弈神道熟练度。
 */
public class GoBoardScreen extends Screen {
	private static final int PANEL_W = 246;
	private static final int PANEL_H = 266;
	private static final int CELL = 24;
	private static final int BOARD_SPAN = CELL * (GoPuzzles.SIZE - 1);

	private final BlockPos boardPos;
	private int puzzleIndex;
	private int[][] board;
	private boolean solved;
	private boolean movedWrong;
	private Component statusText;
	private int statusColor = 0xB8C0CC;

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
		this.statusColor = 0xD0C4A8;
	}

	@Override
	protected void init() {
		int left = (this.width - PANEL_W) / 2;
		int top = (this.height - PANEL_H) / 2;
		int btnY = top + PANEL_H - 26;

		this.addRenderableWidget(Button.builder(Component.translatable("gui.xishen.go.reset"), button ->
				loadPuzzle(this.puzzleIndex)).bounds(left + 14, btnY, 64, 18).build());

		this.addRenderableWidget(Button.builder(Component.translatable("gui.xishen.go.next"), button ->
				loadPuzzle(this.puzzleIndex + 1)).bounds(left + 91, btnY, 64, 18).build());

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
			this.statusColor = 0xE87A7A;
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
			this.statusColor = 0xFFE27A;
			if (player != null) {
				player.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.7F, 1.25F);
			}
			ClientPlayNetworking.send(new PathNetworking.SolveGoPuzzle(this.boardPos, this.puzzleIndex, r, c));
		} else {
			this.movedWrong = true;
			this.statusText = Component.translatable("gui.xishen.go.no_capture");
			this.statusColor = 0xF0A868;
		}
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.renderBackground(graphics, mouseX, mouseY, partialTick);

		int left = (this.width - PANEL_W) / 2;
		int top = (this.height - PANEL_H) / 2;
		GoPuzzles.Puzzle puzzle = GoPuzzles.ALL.get(this.puzzleIndex);

		// 外框面板
		graphics.fill(left, top, left + PANEL_W, top + PANEL_H, 0xEA141216);
		graphics.fill(left, top, left + PANEL_W, top + 1, 0xFF8C6B43);
		graphics.fill(left, top + PANEL_H - 1, left + PANEL_W, top + PANEL_H, 0xFF8C6B43);
		graphics.fill(left, top, left + 1, top + PANEL_H, 0xFF8C6B43);
		graphics.fill(left + PANEL_W - 1, top, left + PANEL_W, top + PANEL_H, 0xFF8C6B43);

		// 标题与残局名
		graphics.drawCenteredString(this.font,
				Component.translatable("gui.xishen.go.header", this.puzzleIndex + 1, GoPuzzles.ALL.size(), puzzle.title()),
				this.width / 2, top + 9, 0xFFE4A0);
		graphics.drawCenteredString(this.font, Component.translatable("gui.xishen.go.turn"),
				this.width / 2, top + 21, 0xB8B8C0);

		// 木质棋盘底板
		int ox = boardOriginX();
		int oy = boardOriginY();
		int pad = 16;
		graphics.fill(ox - pad - 2, oy - pad - 2, ox + BOARD_SPAN + pad + 2, oy + BOARD_SPAN + pad + 2, 0xFF5A3B1C);
		graphics.fill(ox - pad, oy - pad, ox + BOARD_SPAN + pad, oy + BOARD_SPAN + pad, 0xFFCFA05E);

		// 7x7 网格线
		for (int i = 0; i < GoPuzzles.SIZE; i++) {
			int x = ox + i * CELL;
			int y = oy + i * CELL;
			graphics.fill(x, oy, x + 1, oy + BOARD_SPAN + 1, 0xFF332210);
			graphics.fill(ox, y, ox + BOARD_SPAN + 1, y + 1, 0xFF332210);
		}
		// 星位（天元 + 四角星）
		int[][] stars = { { 1, 1 }, { 1, 5 }, { 3, 3 }, { 5, 1 }, { 5, 5 } };
		for (int[] s : stars) {
			int sx = ox + s[1] * CELL;
			int sy = oy + s[0] * CELL;
			graphics.fill(sx - 2, sy - 2, sx + 3, sy + 3, 0xFF2B1B0C);
		}

		// 绘制棋子
		for (int r = 0; r < GoPuzzles.SIZE; r++) {
			for (int c = 0; c < GoPuzzles.SIZE; c++) {
				int cell = this.board[r][c];
				if (cell != GoPuzzles.EMPTY) {
					drawStone(graphics, ox + c * CELL, oy + r * CELL, cell == GoPuzzles.BLACK, false);
				}
			}
		}

		// 悬停落子虚影预览
		if (!this.solved && !this.movedWrong) {
			int hc = (int) Math.round((mouseX - ox) / (double) CELL);
			int hr = (int) Math.round((mouseY - oy) / (double) CELL);
			if (hr >= 0 && hr < GoPuzzles.SIZE && hc >= 0 && hc < GoPuzzles.SIZE && this.board[hr][hc] == GoPuzzles.EMPTY) {
				double gx = ox + hc * CELL;
				double gy = oy + hr * CELL;
				if (Math.hypot(mouseX - gx, mouseY - gy) <= CELL * 0.45) {
					drawStone(graphics, (int) gx, (int) gy, true, true);
				}
			}
		}

		// 底部状态提示
		graphics.drawCenteredString(this.font, this.statusText, this.width / 2, oy + BOARD_SPAN + pad + 10, this.statusColor);

		super.render(graphics, mouseX, mouseY, partialTick);
	}

	private static void drawStone(GuiGraphics graphics, int cx, int cy, boolean black, boolean ghost) {
		int outer = ghost ? 0x6616161C : (black ? 0xFF14141A : 0xFFC0BBB0);
		int inner = ghost ? 0x7724242E : (black ? 0xFF25252E : 0xFFF4F1E8);
		int shine = ghost ? 0x55484858 : (black ? 0xFF4A4A58 : 0xFFFFFFFF);
		// 近似圆形棋子（半径 9px）
		graphics.fill(cx - 8, cy - 5, cx + 9, cy + 6, outer);
		graphics.fill(cx - 5, cy - 8, cx + 6, cy + 9, outer);
		graphics.fill(cx - 7, cy - 7, cx + 8, cy + 8, outer);
		graphics.fill(cx - 6, cy - 6, cx + 7, cy + 7, inner);
		graphics.fill(cx - 4, cy - 5, cx - 1, cy - 2, shine);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
