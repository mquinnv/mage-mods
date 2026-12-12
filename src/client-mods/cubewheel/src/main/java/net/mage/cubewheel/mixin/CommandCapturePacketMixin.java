package net.mage.cubewheel.mixin;

import net.mage.cubewheel.capture.CommandWatcher;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundCommandSuggestionsPacket;
import net.minecraft.network.protocol.game.ClientboundCommandsPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Capture: the server's tab-complete replies and its command tree, read after vanilla handled them (RETURN is only
 * reached on the client thread). Never changes them. Optional: if it does not apply, they are just not captured.
 */
@Mixin(ClientPacketListener.class)
public abstract class CommandCapturePacketMixin {
	@Inject(method = "handleCommandSuggestions", at = @At("RETURN"))
	private void cubewheel$suggestions(ClientboundCommandSuggestionsPacket packet, CallbackInfo ci) {
		try {
			CommandWatcher.suggestions(packet);
		} catch (VirtualMachineError e) {
			throw e;
		} catch (Throwable ignored) {
			// capture only
		}
	}

	@Inject(method = "handleCommands", at = @At("RETURN"))
	private void cubewheel$commands(ClientboundCommandsPacket packet, CallbackInfo ci) {
		try {
			CommandWatcher.tree((ClientPacketListener) (Object) this);
		} catch (VirtualMachineError e) {
			throw e;
		} catch (Throwable ignored) {
			// capture only
		}
	}
}
