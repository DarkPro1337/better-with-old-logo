package me.lukiiy.oldLogo;

import net.minecraft.client.Minecraft;
import net.minecraft.client.render.Lighting;
import net.minecraft.client.render.TextureManager;
import net.minecraft.client.render.block.model.BlockModel;
import net.minecraft.client.render.block.model.BlockModelDispatcher;
import net.minecraft.client.render.renderer.BlendFactor;
import net.minecraft.client.render.renderer.CullFace;
import net.minecraft.client.render.renderer.GLRenderer;
import net.minecraft.client.render.renderer.Shaders;
import net.minecraft.client.render.renderer.State;
import net.minecraft.client.render.texture.Texture;
import net.minecraft.client.render.texture.TextureBuffered;
import net.minecraft.client.render.texture.stitcher.TextureRegistry;
import net.minecraft.client.render.tessellator.TessellatorGeneral;
import net.minecraft.core.block.Block;
import net.minecraft.core.util.helper.LightIndexHelper;
import org.joml.Math;
import org.lwjgl.opengl.GL41;

import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.Map;
import java.util.Random;

public final class LogoRenderer {
    private static final Random RANDOM = new Random();

    private LogoEffectRandomizer[][] logoEffects;
    private String[] cachedLogo;
    private float cachedSpeed = Float.NaN;
    private int cachedGeneration = Integer.MIN_VALUE;
    private TextureBuffered generatedShadowTexture;

    public void tick() {
        OldLogo.ensureConfig();
        if (logoEffects == null || !OldLogo.animation.get()) return;

        for (LogoEffectRandomizer[] column : logoEffects) {
            if (column == null) continue;
            for (LogoEffectRandomizer effect : column) {
                if (effect != null) effect.tick();
            }
        }
    }

    public void render(float delta) {
        OldLogo.ensureConfig();

        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft == null || minecraft.gameWindow == null || minecraft.resolution == null) return;

        String[] logo = OldLogo.logo.get();
        if (LogoLayout.isEmpty(logo)) return;

        ensureEffects(logo);

        int widthPixels = minecraft.gameWindow.getWidthPixels();
        int heightPixels = minecraft.gameWindow.getHeightPixels();
        if (widthPixels <= 0 || heightPixels <= 0) return;

        int viewHeight = LogoProjection.viewportHeight(widthPixels, minecraft.resolution.getScaledWidthScreenCoords());

        GLRenderer.pushFrame();
        try {
            GLRenderer.setShader(Shaders.ITEM);
            GLRenderer.projectionM4f().identity().perspective(
                    LogoProjection.NATIVE_FOV,
                    LogoProjection.aspect(widthPixels, viewHeight),
                    LogoProjection.NEAR_PLANE,
                    LogoProjection.FAR_PLANE
            );
            GLRenderer.viewM4f().identity();
            GL41.glViewport(0, heightPixels - viewHeight, widthPixels, viewHeight);
            GLRenderer.modelM4f().identity();
            GLRenderer.disableState(State.CULL_FACE);
            GLRenderer.setCullFace(CullFace.BACK);
            GLRenderer.setDepthMask(true);
            GLRenderer.enableState(State.DEPTH_TEST);
            Lighting.enableLight(0.5f, 0.16f);

            int logoWidth = LogoLayout.width(logo);
            int logoHeight = LogoLayout.height(logo);
            float[] rotation = LogoLayout.rotation(OldLogo.logoRotation.get());
            Map<Character, String> blockMap = OldLogo.blockMap.get();
            boolean animate = OldLogo.animation.get();
            boolean shadow = OldLogo.shadow.get();
            boolean inverted = OldLogo.invertedBlocks.get();

            for (int pass = 0; pass < 3; pass++) {
                if (pass == 0 && !shadow) continue;

                GLRenderer.pushFrame();
                try {
                    GLRenderer.modelM4f().translate(LogoProjection.CAMERA_X, LogoProjection.CAMERA_Y, LogoProjection.CAMERA_Z);

                    if (pass == 0) {
                        GL41.glClear(GL41.GL_DEPTH_BUFFER_BIT);
                        GLRenderer.modelM4f().translate(0f, -0.4f, 0f);
                        GLRenderer.modelM4f().scale(0.98f, 1f, 1f);
                        GLRenderer.enableState(State.BLEND);
                        GLRenderer.setBlendFunc(BlendFactor.SRC_ALPHA, BlendFactor.ONE_MINUS_SRC_ALPHA);
                    } else if (pass == 1) {
                        GLRenderer.disableState(State.BLEND);
                        GL41.glClear(GL41.GL_DEPTH_BUFFER_BIT);
                    } else {
                        GLRenderer.enableState(State.BLEND);
                        GLRenderer.setBlendFunc(BlendFactor.SRC_COLOR, BlendFactor.ONE);
                    }

                    GLRenderer.modelM4f().scale(1f, -1f, 1f);
                    GLRenderer.modelM4f().rotateX(Math.toRadians(rotation[0]));
                    GLRenderer.modelM4f().rotateY(Math.toRadians(rotation[1]));
                    GLRenderer.modelM4f().rotateZ(Math.toRadians(rotation[2]));
                    GLRenderer.modelM4f().scale(0.89f, 1f, 0.4f);
                    GLRenderer.modelM4f().translate(-logoWidth * 0.5f, -logoHeight * 0.5f, 0f);

                    bindLogoTextures(minecraft, pass == 0);

                    for (int y = 0; y < logoHeight; y++) {
                        for (int x = 0; x < logoWidth; x++) {
                            char character = LogoLayout.charAt(logo, x, y);
                            if (character == ' ') continue;

                            String identifier = blockMap == null ? null : blockMap.get(character);
                            Block<?> block = BlockLookup.resolve(identifier);
                            if (block == null) continue;

                            GLRenderer.pushFrame();
                            try {
                                LogoEffectRandomizer effect = effectAt(x, y);
                                float z = 0f;
                                float blockScale = 1f;
                                float alpha = 1f;

                                if (animate && effect != null) {
                                    z = (float) (effect.current + (effect.target - effect.current) * delta);
                                }
                                if (pass == 0) {
                                    blockScale = z * 0.04f + 1f;
                                    alpha = 1f / blockScale;
                                    z = 0f;
                                }

                                GLRenderer.setColor4f(1f, 1f, 1f, alpha);
                                GLRenderer.modelM4f().translate(x, y, z);
                                GLRenderer.modelM4f().scale(blockScale, blockScale, blockScale);
                                if (!inverted) GLRenderer.modelM4f().rotateX(Math.toRadians(180f));

                                TessellatorGeneral tessellator = GLRenderer.getTessellator();
                                BlockModel<?> model = BlockModelDispatcher.getInstance().getDispatch(block);
                                if (model != null) {
                                    model.renderStandalone(tessellator, 0, LightIndexHelper.lightIndex2i(15, 15));
                                }
                            } finally {
                                GLRenderer.popFrame();
                            }
                        }
                    }
                } finally {
                    GLRenderer.popFrame();
                }
            }
        } catch (Exception e) {
            OldLogo.LOGGER.error("Failed to render the old logo", e);
        } finally {
            Lighting.disable();
            GLRenderer.popFrame();
            restoreGuiState(minecraft, widthPixels, heightPixels);
        }
    }

    private static void restoreGuiState(Minecraft minecraft, int widthPixels, int heightPixels) {
        GL41.glViewport(0, 0, widthPixels, heightPixels);
        GL41.glActiveTexture(GL41.GL_TEXTURE0);
        GL41.glClear(GL41.GL_DEPTH_BUFFER_BIT);
        minecraft.getGuiProjectionMatrix(GLRenderer.projectionM4f());
        minecraft.getGuiViewMatrix(GLRenderer.viewM4f());
    }

    private void bindLogoTextures(Minecraft minecraft, boolean shadowPass) {
        TextureRegistry.worldAtlas.bind();

        Texture emissive = TextureRegistry.worldAtlas.layerTextureMap.get("emissive");
        if (emissive != null) {
            GL41.glActiveTexture(GL41.GL_TEXTURE2);
            emissive.bind();
        }

        Texture maskColor = TextureRegistry.worldAtlas.layerTextureMap.get("maskColor");
        if (maskColor != null) {
            GL41.glActiveTexture(GL41.GL_TEXTURE3);
            maskColor.bind();
        }

        GL41.glActiveTexture(GL41.GL_TEXTURE0);

        if (shadowPass) bindShadowTexture(minecraft.textureManager);
    }

    private void bindShadowTexture(TextureManager textureManager) {
        Texture shadowTexture = textureManager.loadTextureNoDefault("/title/black.png");
        if (shadowTexture == null) {
            if (generatedShadowTexture == null) {
                BufferedImage image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
                image.setRGB(0, 0, 0xFF000000);
                generatedShadowTexture = textureManager.loadBufferedTexture(image);
            }
            shadowTexture = generatedShadowTexture;
        }

        if (shadowTexture != null) shadowTexture.bind();
    }

    private void ensureEffects(String[] logo) {
        float speed = LogoLayout.animationSpeed(OldLogo.animationSpeed.get());
        int generation = OldLogo.configGeneration();
        if (logoEffects != null && generation == cachedGeneration && Arrays.equals(cachedLogo, logo) && cachedSpeed == speed) return;

        int width = LogoLayout.width(logo);
        int height = LogoLayout.height(logo);
        logoEffects = new LogoEffectRandomizer[width][height];
        cachedLogo = logo == null ? null : logo.clone();
        cachedSpeed = speed;
        cachedGeneration = generation;

        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                logoEffects[x][y] = new LogoEffectRandomizer(RANDOM, x, y, speed);
            }
        }
    }

    private LogoEffectRandomizer effectAt(int x, int y) {
        if (logoEffects == null || x < 0 || y < 0 || x >= logoEffects.length) return null;
        if (logoEffects[x] == null || y >= logoEffects[x].length) return null;
        return logoEffects[x][y];
    }
}
