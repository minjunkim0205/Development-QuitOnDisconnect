package com.dubu.quitondisconnect;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;

/** Stands in for a vanilla button that would lead back to a menu, and quits the game instead. */
final class QuitButton extends Button.Plain {
	private static final Component LABEL = Component.translatable("quit-on-disconnect.menu.quit");

	private final Minecraft minecraft;
	private final Button original;
	private final boolean pressOriginal;

	/** @param pressOriginal run the vanilla action first, for screens whose connection {@link Minecraft#stop()} does not close */
	QuitButton(Minecraft minecraft, Button original, boolean pressOriginal) {
		super(original.getX(), original.getY(), original.getWidth(), original.getHeight(), LABEL, button -> { }, DEFAULT_NARRATION);
		this.minecraft = minecraft;
		this.original = original;
		this.pressOriginal = pressOriginal;
		syncWithOriginal();
	}

	/** Vanilla keeps moving and enabling the button it created, so its state has to be copied over. */
	void syncWithOriginal() {
		setRectangle(original.getWidth(), original.getHeight(), original.getX(), original.getY());
		active = original.active;
		visible = original.visible;
	}

	@Override
	public void onPress(InputWithModifiers input) {
		try {
			if (pressOriginal) {
				original.onPress(input);
			}
		} finally {
			// Once the game loop ends, Minecraft leaves the current server itself before exiting.
			minecraft.stop();
		}
	}
}
