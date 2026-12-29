package com.xishen.path;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;

/**
 * 弈神道 7×7 围棋吃子残局题库与真实气数/提子规则引擎。
 *
 * <p>棋盘编码：'.' 空位，'B' 黑子（玩家执黑先行），'W' 白子（目标被提子）。
 * 所有残局均为一手提吃（黑先落一子即可令至少一块白棋气尽提子）。
 */
public final class GoPuzzles {
	public static final int SIZE = 7;
	public static final int EMPTY = 0;
	public static final int BLACK = 1;
	public static final int WHITE = 2;

	public record Puzzle(int id, String title, String hint, String[] rows) {
		public int[][] createBoard() {
			int[][] board = new int[SIZE][SIZE];
			for (int r = 0; r < SIZE; r++) {
				for (int c = 0; c < SIZE; c++) {
					char ch = this.rows[r].charAt(c);
					board[r][c] = ch == 'B' ? BLACK : (ch == 'W' ? WHITE : EMPTY);
				}
			}
			return board;
		}
	}

	public record MoveResult(boolean legal, boolean suicide, int captured, String messageKey) {
	}

	/** 12 道经围棋规则校验的精选一手提子残局（角部吃、边线吃、双子吃、门吃收尾、虎口提子、双提等） */
	public static final List<Puzzle> ALL = List.of(
			new Puzzle(0, "角部收气", "白子被逼入角隅，黑先一手紧尽最后一气。", new String[] {
					"WB.....",
					".B.....",
					".......",
					".......",
					".......",
					".......",
					"......."
			}),
			new Puzzle(1, "边线断吃", "沿边两颗白子仅剩一线生机，寻其最后一口气。", new String[] {
					"..BWWB.",
					"...B...",
					".......",
					".......",
					".......",
					".......",
					"......."
			}),
			new Puzzle(2, "中腹抱吃", "中腹孤白三面合围，一手封口即可提吃。", new String[] {
					".......",
					"...B...",
					"..BWB..",
					".......",
					".......",
					".......",
					"......."
			}),
			new Puzzle(3, "双子联提", "两颗白子相连只余一气，切莫走漏。", new String[] {
					".......",
					"..BB...",
					".BWWB..",
					"..B....",
					".......",
					".......",
					"......."
			}),
			new Puzzle(4, "三角提吃", "三子曲尺白块气紧，黑先直取咽喉。", new String[] {
					".......",
					"..BB...",
					".BWWB..",
					".BW....",
					"..B....",
					".......",
					"......."
			}),
			new Puzzle(5, "右下角杀", "白二子贴角苦撑，黑一子断其归路。", new String[] {
					".......",
					".......",
					".......",
					".......",
					".....BB",
					"....BWW",
					".....B."
			}),
			new Puzzle(6, "一子双提", "一子落下可同时紧尽两块白棋之气！", new String[] {
					".......",
					"..B.B..",
					".BW.WB.",
					"..B.B..",
					".......",
					".......",
					"......."
			}),
			new Puzzle(7, "倒扑前夜", "角部三白仅留一空眼，黑直接落眼提子。", new String[] {
					"WWB....",
					".WB....",
					"BB.....",
					".......",
					".......",
					".......",
					"......."
			}),
			new Puzzle(8, "边腹长龙", "三颗白子一线排开，围三缺一，速落绝杀。", new String[] {
					".......",
					"..BBB..",
					".BWWWB.",
					"..B.B..",
					".......",
					".......",
					"......."
			}),
			new Puzzle(9, "星位擒龙", "星位白块已入瓮中，补全包围网。", new String[] {
					".......",
					"...BB..",
					"..BWWB.",
					"..BWWB.",
					"...B...",
					".......",
					"......."
			}),
			new Puzzle(10, "左翼劫杀", "左边白三子靠边求活，实则只剩一气。", new String[] {
					".......",
					"B......",
					"WB.....",
					"WWB....",
					"B.B....",
					".......",
					"......."
			}),
			new Puzzle(11, "十字合围", "棋盘正中四子阵型，找到那处令白棋全灭的急所。", new String[] {
					".......",
					"...B...",
					"..BWB..",
					".BWWWB.",
					"..B.B..",
					"...B...",
					"......."
			})
	);

	private static final int[][] DIRS = { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } };

	private GoPuzzles() {
	}

	public static Puzzle byId(int id) {
		if (id < 0 || id >= ALL.size()) {
			return null;
		}
		return ALL.get(id);
	}

	/**
	 * 在棋盘上执行一步黑棋落子（直接修改 board），按真实围棋规则提走无气白子并检查禁入点。
	 */
	public static MoveResult playBlack(int[][] board, int r, int c) {
		if (r < 0 || r >= SIZE || c < 0 || c >= SIZE || board[r][c] != EMPTY) {
			return new MoveResult(false, false, 0, "gui.xishen.go.occupied");
		}
		board[r][c] = BLACK;

		int captured = 0;
		for (int[] d : DIRS) {
			int nr = r + d[0];
			int nc = c + d[1];
			if (inBounds(nr, nc) && board[nr][nc] == WHITE) {
				List<int[]> group = collectGroup(board, nr, nc, WHITE);
				if (countLiberties(board, group) == 0) {
					for (int[] cell : group) {
						board[cell[0]][cell[1]] = EMPTY;
						captured++;
					}
				}
			}
		}

		// 若未提子且己方落子后无气，则为围棋禁入点（自杀），撤回落子
		if (captured == 0) {
			List<int[]> selfGroup = collectGroup(board, r, c, BLACK);
			if (countLiberties(board, selfGroup) == 0) {
				board[r][c] = EMPTY;
				return new MoveResult(false, true, 0, "gui.xishen.go.suicide");
			}
			return new MoveResult(true, false, 0, "gui.xishen.go.no_capture");
		}
		return new MoveResult(true, false, captured, "gui.xishen.go.solved");
	}

	/** 校验某题在指定坐标落黑子是否能一手提子（供服务端校验防作弊） */
	public static boolean isWinningMove(int puzzleId, int r, int c) {
		Puzzle puzzle = byId(puzzleId);
		if (puzzle == null) {
			return false;
		}
		int[][] board = puzzle.createBoard();
		MoveResult res = playBlack(board, r, c);
		return res.legal() && res.captured() > 0;
	}

	public static List<int[]> collectGroup(int[][] board, int startR, int startC, int color) {
		boolean[][] visited = new boolean[SIZE][SIZE];
		List<int[]> stones = new ArrayList<>();
		Queue<int[]> queue = new ArrayDeque<>();
		queue.add(new int[] { startR, startC });
		visited[startR][startC] = true;
		while (!queue.isEmpty()) {
			int[] cur = queue.poll();
			stones.add(cur);
			for (int[] d : DIRS) {
				int nr = cur[0] + d[0];
				int nc = cur[1] + d[1];
				if (inBounds(nr, nc) && !visited[nr][nc] && board[nr][nc] == color) {
					visited[nr][nc] = true;
					queue.add(new int[] { nr, nc });
				}
			}
		}
		return stones;
	}

	public static int countLiberties(int[][] board, List<int[]> group) {
		boolean[][] seen = new boolean[SIZE][SIZE];
		int liberties = 0;
		for (int[] cell : group) {
			for (int[] d : DIRS) {
				int nr = cell[0] + d[0];
				int nc = cell[1] + d[1];
				if (inBounds(nr, nc) && board[nr][nc] == EMPTY && !seen[nr][nc]) {
					seen[nr][nc] = true;
					liberties++;
				}
			}
		}
		return liberties;
	}

	private static boolean inBounds(int r, int c) {
		return r >= 0 && r < SIZE && c >= 0 && c < SIZE;
	}
}
