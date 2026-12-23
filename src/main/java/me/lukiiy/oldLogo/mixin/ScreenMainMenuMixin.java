package me.lukiiy.oldLogo.mixin;

import me.lukiiy.oldLogo.LogoMode;
import me.lukiiy.oldLogo.LogoRenderer;
import me.lukiiy.oldLogo.OldLogo;
import me.lukiiy.oldLogo.OldLogoSettings;
import net.minecraft.client.gui.ScreenMainMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ScreenMainMenu.class, remap = false)
public class ScreenMainMenuMixin {
    @Unique
    private final LogoRenderer oldLogo$renderer = new LogoRenderer();

    @Inject(method = "<init>()V", at = @At("RETURN"))
    private void oldLogo$applyStartupMode(CallbackInfo ci) {
        OldLogoSettings.applyStartupLogoMode();
    }

    @Redirect(
            method = "render(IIF)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/ScreenMainMenu;drawTexturedModalRect(IIIIIIDD)V")
    )
    private void oldLogo$skipVanillaLogo(ScreenMainMenu instance, int x, int y, int u, int v, int width, int height, double uScale, double vScale) {
        if (oldLogo$customMode() && u == 0 && v == 0 && width == 274 && height == 50) return;

        instance.drawTexturedModalRect(x, y, u, v, width, height, uScale, vScale);
    }

    @Inject(method = "drawLogo(F)V", at = @At("HEAD"), cancellable = true)
    private void oldLogo$skipBuiltinBlockLogo(float partialTick, CallbackInfo ci) {
        if (oldLogo$customMode()) ci.cancel();
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void oldLogo$tick(CallbackInfo ci) {
        if (oldLogo$customMode()) oldLogo$renderer.tick();
    }

    @Inject(method = "mouseClicked(III)V", at = @At("RETURN"))
    private void oldLogo$syncNativeLogoClick(int mouseX, int mouseY, int button, CallbackInfo ci) {
        OldLogoSettings.syncAfterNativeLogoClick();
    }

    @Inject(method = "render(IIF)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/ScreenMainMenu;renderBackground()V", shift = At.Shift.AFTER))
    private void oldLogo$render(int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (oldLogo$customMode()) oldLogo$renderer.render(delta);
    }

    @Unique
    private static boolean oldLogo$customMode() {
        OldLogo.ensureConfig();
        return LogoMode.from(OldLogo.logoMode.get()).usesCustomRenderer();
    }
}
