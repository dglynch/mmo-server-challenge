package com.dglynch.frogmountain.server;

import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ServerLauncher {
    private static final Logger LOGGER = LoggerFactory.getLogger(ServerLauncher.class);

    void main() {
        LOGGER.info("Launched Frog Mountain backend game server");

        var port = Integer.parseInt(Optional.ofNullable(System.getenv("PORT")).orElse("7000"));

        try {
            var udpServer = new UdpServer(port, port + 15);
            udpServer.startServer();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            LOGGER.error("Execution was interrupted", e);
        }
    }
}
