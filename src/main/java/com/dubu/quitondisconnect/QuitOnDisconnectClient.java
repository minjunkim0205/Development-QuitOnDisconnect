package com.dubu.quitondisconnect;

import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class QuitOnDisconnectClient implements ClientModInitializer {
	private static final Logger LOGGER = LoggerFactory.getLogger("quit-on-disconnect");
	private static final String DISCONNECT_KEY = "menu.disconnect";
	private static final Component QUIT_LABEL = Component.translatable("quit-on-disconnect.menu.quit");

	@Override
	public void onInitializeClient() {
		// AFTER_INIT also fires when the window is resized, so the button always follows the new layout.
		ScreenEvents.AFTER_INIT.register((minecraft, screen, width, height) -> {
			// isLocalServer() is also true while hosting a LAN world.
			// showsPauseMenu() is false for the button-less F3+Esc pause.
			if (screen instanceof PauseScreen pause && pause.showsPauseMenu() && !minecraft.isLocalServer()) {
				replaceDisconnectButton(minecraft, pause);
			}
		});
	}

	private static void replaceDisconnectButton(Minecraft minecraft, PauseScreen screen) {
		List<AbstractWidget> widgets = Screens.getWidgets(screen);

		for (int i = 0; i < widgets.size(); i++) {
			AbstractWidget widget = widgets.get(i);

			if (widget instanceof Button && isDisconnectLabel(widget.getMessage())) {
				// Once the game loop ends, Minecraft closes the server connection itself before exiting.
				widgets.set(i, Button.builder(QUIT_LABEL, button -> minecraft.stop())
						.bounds(widget.getX(), widget.getY(), widget.getWidth(), widget.getHeight())
						.build());
				return;
			}
		}

		LOGGER.warn("Could not find the '{}' button on the pause screen; leaving the menu unchanged", DISCONNECT_KEY);
	}

	private static boolean isDisconnectLabel(Component message) {
		return message.getContents() instanceof TranslatableContents contents && DISCONNECT_KEY.equals(contents.getKey());
	}
}
