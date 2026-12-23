package me.lukiiy.oldLogo.mixin;

import me.lukiiy.oldLogo.OldLogoSettings;
import net.minecraft.client.gui.options.ScreenOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ScreenOptions.class, remap = false)
public class ScreenOptionsMixin {
    @Inject(method = "removed", at = @At("HEAD"))
    private void oldLogo$persistSettings(CallbackInfo ci) {
        OldLogoSettings.persistIfNeeded();
    }
}
