package com.dglynch.frogmountain.server;

import io.netty.bootstrap.Bootstrap;
import io.netty.buffer.PooledByteBufAllocator;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFactory;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelOption;
import io.netty.channel.FixedRecvByteBufAllocator;
import io.netty.channel.MultiThreadIoEventLoopGroup;
import io.netty.channel.WriteBufferWaterMark;
import io.netty.channel.nio.NioIoHandler;
import io.netty.channel.socket.DatagramChannel;
import io.netty.channel.socket.nio.NioDatagramChannel;
import io.netty.channel.uring.IoUring;
import io.netty.channel.uring.IoUringChannelOption;
import io.netty.channel.uring.IoUringDatagramChannel;
import io.netty.channel.uring.IoUringIoHandler;
import java.util.ArrayList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class UdpServer {
    private static final Logger LOGGER = LoggerFactory.getLogger(UdpServer.class);

    private final int startingPort;
    private final int endingPort;

    public UdpServer(int startingPort, int endingPort) {
        if (startingPort > endingPort) {
            throw new IllegalArgumentException("startingPort > endingPort");
        }
        this.startingPort = startingPort;
        this.endingPort = endingPort;
    }

    public void startServer() throws InterruptedException {
        var cpuCount = Runtime.getRuntime().availableProcessors();
        var nettyThreadCount = cpuCount == 1 ? 1 : cpuCount - 1;
        var ioHandlerFactory = IoUring.isAvailable() ? IoUringIoHandler.newFactory() : NioIoHandler.newFactory();
        var group = new MultiThreadIoEventLoopGroup(nettyThreadCount, ioHandlerFactory);
        var cookies = new CookieService();
        var sessions = new SessionRegistry(cookies, new WelcomeFactory());

        try {
            ChannelFactory<? extends DatagramChannel> channelFactory =
                    IoUring.isAvailable() ? IoUringDatagramChannel::new : NioDatagramChannel::new;

            var bootstrap = new Bootstrap()
                    .group(group)
                    .channelFactory(channelFactory)
                    .option(ChannelOption.ALLOCATOR, PooledByteBufAllocator.DEFAULT)
                    .option(ChannelOption.RECVBUF_ALLOCATOR, new FixedRecvByteBufAllocator(1400))
                    .option(ChannelOption.SO_RCVBUF, 4 * 1024 * 1024)
                    .option(ChannelOption.SO_SNDBUF, 16 * 1024 * 1024)
                    .option(
                            ChannelOption.WRITE_BUFFER_WATER_MARK,
                            new WriteBufferWaterMark(8 * 1024 * 1024, 16 * 1024 * 1024))
                    .handler(new ChannelInitializer<DatagramChannel>() {
                        @Override
                        protected void initChannel(DatagramChannel datagramChannel) {
                            datagramChannel.pipeline().addLast(new DatagramPacketHandler(cookies, sessions));
                        }
                    });

            int channelsPerPort;
            if (IoUring.isAvailable()) {
                bootstrap.option(IoUringChannelOption.SO_REUSEPORT, true);
                channelsPerPort = nettyThreadCount;
                LOGGER.debug("Using IoUringDatagramChannel");
            } else {
                channelsPerPort = 1;
                LOGGER.debug("Using NioDatagramChannel");
            }

            var channels = new ArrayList<Channel>((endingPort - startingPort + 1) * channelsPerPort);
            for (var port = startingPort; port <= endingPort; port++) {
                for (var i = 0; i < channelsPerPort; i++) {
                    channels.add(bootstrap.bind(port).sync().channel());
                }
            }
            LOGGER.debug("Bound all channels");

            for (var channel : channels) {
                channel.closeFuture().sync();
            }
        } finally {
            LOGGER.debug("Shutting down gracefully");
            group.shutdownGracefully().sync();
        }
    }
}
