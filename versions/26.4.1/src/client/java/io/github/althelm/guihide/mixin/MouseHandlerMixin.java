package io.github.althelm.guihide.mixin;

import net.minecraft.client.MouseHandler;
import net.minecraft.client.player.LocalPlayer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import io.github.althelm.guihide.GuiHideClient;

/**
 * Camera lock: while locked, the mouse-look turn applied by
 * {@code MouseHandler#turnPlayer} is swallowed, so the camera stays
 * exactly where it was no matter how the mouse moves. Movement keys
 * and everything else keep working; only rotation is frozen.
 *
 * <p>Redirecting the {@code LocalPlayer.turn} call (instead of cancelling
 * {@code turnPlayer} itself) keeps this mixin independent of
 * {@code turnPlayer}'s exact signature, which differs between
 * Minecraft versions.</p>
 */
@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
	@Redirect(
		method = "turnPlayer",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
	private void guiHide$onPlayerTurn(LocalPlayer player, double yaw, double pitch) {
		if (!GuiHideClient.isCameraLocked()) {
			player.turn(yaw, pitch);
		}
	}
}
