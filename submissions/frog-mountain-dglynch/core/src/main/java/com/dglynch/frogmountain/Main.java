package com.dglynch.frogmountain;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.ScreenUtils;
import java.util.Objects;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Main extends ApplicationAdapter {
    private static final Logger LOGGER = LoggerFactory.getLogger(Main.class);

    private @Nullable SpriteBatch batch;
    private @Nullable Texture image;

    @Override
    public void create() {
        batch = new SpriteBatch();
        image = new Texture("libgdx.png");
        LOGGER.debug("Created native resources");
    }

    @Override
    public void render() {
        ScreenUtils.clear(0.15f, 0.15f, 0.2f, 1f);
        Objects.requireNonNull(batch).begin();
        batch.draw(image, 140, 210);
        batch.end();
    }

    @Override
    public void dispose() {
        Objects.requireNonNull(batch).dispose();
        Objects.requireNonNull(image).dispose();
        LOGGER.debug("Disposed of native resources");
    }
}
