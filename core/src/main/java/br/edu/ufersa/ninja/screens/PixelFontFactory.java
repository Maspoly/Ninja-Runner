package br.edu.ufersa.ninja.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;

public final class PixelFontFactory {
    private static final String FONT_PATH = "fonts/PressStart2P-Regular.ttf";

    private PixelFontFactory() {
    }

    public static BitmapFont create(int size) {
        if (size <= 0 || size % 8 != 0) {
            throw new IllegalArgumentException("Pixel font size must be a positive multiple of 8.");
        }

        FreeTypeFontGenerator generator = new FreeTypeFontGenerator(Gdx.files.internal(FONT_PATH));
        try {
            FreeTypeFontGenerator.FreeTypeFontParameter parameter =
                    new FreeTypeFontGenerator.FreeTypeFontParameter();
            parameter.size = size;
            parameter.color = NinjaPalette.TEXT;
            parameter.minFilter = Texture.TextureFilter.Nearest;
            parameter.magFilter = Texture.TextureFilter.Nearest;

            BitmapFont font = generator.generateFont(parameter);
            font.getRegion().getTexture().setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            return font;
        } finally {
            generator.dispose();
        }
    }
}
