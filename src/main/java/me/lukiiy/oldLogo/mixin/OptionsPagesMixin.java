package me.lukiiy.oldLogo.mixin;

import me.lukiiy.oldLogo.OldLogoSettings;
import net.minecraft.client.gui.options.data.OptionsPages;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = OptionsPages.class, remap = false)
public class OptionsPagesMixin {
    @Inject(method = "init", at = @At("TAIL"))
    private static void oldLogo$registerOptions(CallbackInfo ci) {
        OldLogoSettings.registerPage();
    }
}
