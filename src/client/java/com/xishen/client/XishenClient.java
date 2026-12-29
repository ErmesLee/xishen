package com.xishen.client;

import com.xishen.entity.XishenEntities;
import com.xishen.path.PathNetworking;
import com.xishen.path.PathType;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;

import org.lwjgl.glfw.GLFW;

/**
 * 仅客户端入口：实体渲染、按键绑定、背包神道按钮，以及「神道星邀请」「围棋残局」界面接收。
 */
public class XishenClient implements ClientModInitializer {
	/** 打开神道界面的按键（默认 K） */
	public static final KeyMapping OPEN_PATHS = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.xishen.paths", GLFW.GLFW_KEY_K, "category.xishen"));

	/** 若收到邀请时玩家正在使用容器界面，暂存至关闭后再安全弹出 */
	private static PathType queuedInvite = null;

	@Override
	public void onInitializeClient() {
		EntityRendererRegistry.register(XishenEntities.FLESH_BOAT, FleshBoatRenderer::new);
		EntityRendererRegistry.register(XishenEntities.WOODEN_PUPPET, PuppetRenderer::new);

		// 接收服务端「神道星邀请」通知
		ClientPlayNetworking.registerGlobalReceiver(PathNetworking.OpenPathInvite.TYPE, (payload, context) -> {
			PathType type = PathType.byId(payload.pathId());
			if (type == null) {
				return;
			}
			context.client().execute(() -> {
				if (context.client().player == null) {
					return;
				}
				if (context.client().screen == null || context.client().screen instanceof PathScreen) {
					queuedInvite = null;
					context.client().setScreen(new PathInviteScreen(type));
				} else {
					queuedInvite = type;
				}
			});
		});

		// 接收服务端「棋盘残局」打开指令
		ClientPlayNetworking.registerGlobalReceiver(PathNetworking.OpenGoBoard.TYPE, (payload, context) ->
				context.client().execute(() -> {
					if (context.client().player != null) {
						context.client().setScreen(new GoBoardScreen(payload.boardPos(), payload.puzzleId()));
					}
				}));

		// 按键打开神道界面 + 延迟弹出容器关闭后的神道星邀请
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client.player == null) {
				queuedInvite = null;
				return;
			}
			if (queuedInvite != null && client.screen == null) {
				PathType type = queuedInvite;
				queuedInvite = null;
				client.setScreen(new PathInviteScreen(type));
				return;
			}
			while (OPEN_PATHS.consumeClick()) {
				client.setScreen(new PathScreen());
			}
		});

		// 背包界面左侧「神道」按钮
		ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
			if (!(screen instanceof InventoryScreen)) {
				return;
			}
			int guiLeft = (screen.width - 176) / 2;
			int guiTop = (screen.height - 166) / 2;
			Screens.getButtons(screen).add(Button.builder(Component.translatable("gui.xishen.paths.button"), button ->
					client.setScreen(new PathScreen()))
					.bounds(guiLeft - 26, guiTop + 4, 24, 20).build());
		});
	}
}
