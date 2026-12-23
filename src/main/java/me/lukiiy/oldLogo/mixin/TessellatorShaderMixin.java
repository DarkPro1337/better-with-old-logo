package me.lukiiy.oldLogo.mixin;

import me.lukiiy.oldLogo.BackgroundScroll;
import net.minecraft.client.render.tessellator.TessellatorShader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = TessellatorShader.class, remap = false)
public class TessellatorShaderMixin {
    @ModifyVariable(method = "setTextureUV(DD)V", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private double oldLogo$scrollBackgroundV(double v) {
        return BackgroundScroll.apply(v);
    }
}
