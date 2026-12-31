package com.dubu.quitondisconnect;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.dialog.DialogScreen;
import net.minecraft.client.gui.screens.multiplayer.ServerReconfigScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class QuitOnDisconnectClient implements ClientModInitializer {
	private static final Logger LOGGER = LoggerFactory.getLogger("quit-on-disconnect");

	/** Screens first opened in singleplayer. isLocalServer() turns false while a disconnect screen is still open. */
	private final Set<Screen> singleplayerScreens = Collections.newSetFromMap(new WeakHashMap<>());

	/**
	 * @param labelKeys     translation keys of the button that leaves the server
	 * @param pressOriginal see {@link QuitButton}
	 */
	private record Target(Set<String> labelKeys, boolean pressOriginal) {
	}

	@Override
	public void onInitializeClient() {
		// AFTER_INIT also fires when the window is resized.
		ScreenEvents.AFTER_INIT.register((minecraft, screen, width, height) -> {
			Target target = findTarget(screen);

			if (target == null) {
				return;
			}

			// isLocalServer() is also true while hosting a LAN world.
			if (minecraft.isLocalServer()) {
				singleplayerScreens.add(screen);
			}

			if (!singleplayerScreens.contains(screen)) {
				installQuitButton(minecraft, screen, target);
			}
		});
	}

	private static @Nullable Target findTarget(Screen screen) {
		return switch (screen) {
			// showsPauseMenu() is false for the button-less F3+Esc pause.
			case PauseScreen pause when pause.showsPauseMenu() -> new Target(Set.of("menu.disconnect"), false);
			case DeathScreen _ -> new Target(Set.of("deathScreen.titleScreen"), false);
			case DisconnectedScreen _ -> new Target(Set.of("gui.toMenu", "gui.toTitle", "gui.toRealms", "gui.back"), false);
			case ConnectScreen _ -> new Target(Set.of("gui.cancel"), true);
			case ServerReconfigScreen _ -> new Target(Set.of("menu.disconnect"), true);
			case DialogScreen.WarningScreen _ -> new Target(Set.of("menu.disconnect"), true);
			default -> null;
		};
	}

	private static void installQuitButton(Minecraft minecraft, Screen screen, Target target) {
		QuitButton quitButton = findOrReplace(minecraft, screen, target);

		if (quitButton == null) {
			LOGGER.warn("Could not find a button labelled {} on {}; leaving the screen unchanged", target.labelKeys(), screen.getClass().getSimpleName());
			return;
		}

		quitButton.syncWithOriginal();
		// Per-screen events are reset on every init and resize, so this never registers twice.
		ScreenEvents.afterTick(screen).register(_ -> quitButton.syncWithOriginal());
	}

	private static @Nullable QuitButton findOrReplace(Minecraft minecraft, Screen screen, Target target) {
		List<AbstractWidget> widgets = Screens.getWidgets(screen);

		for (int i = 0; i < widgets.size(); i++) {
			AbstractWidget widget = widgets.get(i);

			// Some screens keep their widgets on resize, so the button may already be in place.
			if (widget instanceof QuitButton quitButton) {
				return quitButton;
			}

			if (widget instanceof Button original && hasLabel(original.getMessage(), target.labelKeys())) {
				QuitButton quitButton = new QuitButton(minecraft, original, target.pressOriginal());
				widgets.set(i, quitButton);

				// Otherwise Enter would still press the vanilla button.
				if (screen.getFocused() == original) {
					screen.setFocused(quitButton);
				}

				return quitButton;
			}
		}

		return null;
	}

	private static boolean hasLabel(Component message, Set<String> keys) {
		return message.getContents() instanceof TranslatableContents contents && keys.contains(contents.getKey());
	}
}
