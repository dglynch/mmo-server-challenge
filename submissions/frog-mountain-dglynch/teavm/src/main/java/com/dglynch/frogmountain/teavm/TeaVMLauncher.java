package com.dglynch.frogmountain.teavm;

import com.dglynch.frogmountain.Main;
import com.github.xpenatan.gdx.teavm.backends.web.WebApplication;
import com.github.xpenatan.gdx.teavm.backends.web.WebApplicationConfiguration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TeaVMLauncher {
    private static final Logger LOGGER = LoggerFactory.getLogger(TeaVMLauncher.class);

    void main() {
        LOGGER.info("Launched Frog Mountain HTML game client");

        WebApplicationConfiguration config = new WebApplicationConfiguration("canvas");
        config.width = 0;
        config.height = 0;

        new WebApplication(new Main(), config);
    }
}
