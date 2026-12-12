package net.mage.cubewheel.mixin;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import java.util.concurrent.CompletableFuture;
import net.mage.cubewheel.capture.CommandWatcher;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Capture: notes the text each server tab-complete request is for, by its id (read only). Optional. */
@Mixin(ClientSuggestionProvider.class)
public abstract class CommandSuggestionRequestMixin {
	@Shadow private int pendingSuggestionsId;

	@Inject(method = "customSuggestion", at = @At("RETURN"))
	private void cubewheel$requested(CommandContext<?> context, CallbackInfoReturnable<CompletableFuture<Suggestions>> cir) {
		try {
			CommandWatcher.requested(pendingSuggestionsId, context.getInput());
		} catch (VirtualMachineError e) {
			throw e;
		} catch (Throwable ignored) {
			// capture only: never break tab-completion
		}
	}
}
