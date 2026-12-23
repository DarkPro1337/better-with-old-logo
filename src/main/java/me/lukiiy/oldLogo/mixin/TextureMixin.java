package me.lukiiy.oldLogo.mixin;

import me.lukiiy.oldLogo.BackgroundScroll;
import net.minecraft.client.render.texture.Texture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Texture.class, remap = false)
public class TextureMixin {
    @Inject(method = "bind()Z", at = @At("RETURN"))
    private void oldLogo$trackBind(CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) BackgroundScroll.onTextureBound((Texture) (Object) this);
    }

    @Inject(method = "unbind()V", at = @At("HEAD"))
    private void oldLogo$trackUnbind(CallbackInfo ci) {
        BackgroundScroll.onTextureUnbound();
    }
}
