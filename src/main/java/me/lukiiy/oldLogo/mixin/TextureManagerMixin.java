package me.lukiiy.oldLogo.mixin;

import me.lukiiy.oldLogo.BackgroundScroll;
import net.minecraft.client.render.TextureManager;
import net.minecraft.client.render.texture.Texture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = TextureManager.class, remap = false)
public class TextureManagerMixin {
    @Inject(method = "loadTexture(Ljava/lang/String;)Lnet/minecraft/client/render/texture/Texture;", at = @At("RETURN"))
    private void oldLogo$rememberBackground(String path, CallbackInfoReturnable<Texture> cir) {
        BackgroundScroll.rememberTexture(path, cir.getReturnValue());
    }
}
