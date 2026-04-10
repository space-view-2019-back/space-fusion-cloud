package com.ht.cloud.netty.server;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.entity.BProviderTcp;
import com.ht.cloud.netty.handler.AsciiStringHandler;
import com.ht.cloud.netty.handler.GpsDataHandler;
import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.*;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import io.netty.handler.codec.bytes.ByteArrayDecoder;
import io.netty.handler.codec.bytes.ByteArrayEncoder;
import io.netty.handler.codec.string.StringDecoder;
import io.netty.handler.codec.string.StringEncoder;
import io.netty.handler.logging.LogLevel;
import io.netty.handler.logging.LoggingHandler;
import io.netty.handler.timeout.IdleStateHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import jakarta.annotation.PreDestroy;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

/**
 * Netty服务端
 * 用于接收GPS设备发送的HEX数据
 * 与SpringBoot集成，实现自动启动和优雅关闭
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GpsNettyServer {

    private Channel channel;

    private BProviderTcp serverInfo;

    private EventLoopGroup bossGroup;

    private EventLoopGroup workerGroup;

    public GpsNettyServer(BProviderTcp serverInfo) {
        super();
        this.serverInfo = serverInfo;
        // 统一从缓存中获取，避免赛值
    }

    public void close() {
        log.info("{} GpsNettyServer服务关闭。。", serverInfo.getName());
        if (ObjectUtil.isNotNull(channel)) {
            this.channel.close();
            this.bossGroup.shutdownGracefully();
            this.workerGroup.shutdownGracefully();
        }
    }

    public void start() {
        new Thread(() -> {
            log.info("{} GpsNettyServer服务启动 {}", serverInfo.getProviderId(),
                    serverInfo.getPort());
            try {
                startServer();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    public void startServer() {
        this.bossGroup = new NioEventLoopGroup();
        this.workerGroup = new NioEventLoopGroup();
        ServerBootstrap bootstrap = new ServerBootstrap();
        bootstrap.group(bossGroup, workerGroup).channel(NioServerSocketChannel.class)
                .childOption(ChannelOption.SO_KEEPALIVE, true)
                .childHandler(new ChannelInitializer<SocketChannel>() {
                    @Override
                    protected void initChannel(SocketChannel socketChannel) throws Exception {
                        ChannelPipeline pipeline = socketChannel.pipeline();
                        pipeline.addLast(new ByteArrayDecoder());
                        pipeline.addLast(new ByteArrayEncoder());
                        // ASCII 编解码
                        pipeline.addLast(
                                new IdleStateHandler(10, 10, 10, TimeUnit.MINUTES));
                        pipeline.addLast("handler", new GpsDataHandler());
                    }
                });
        try {
            ChannelFuture f = bootstrap.bind(serverInfo.getPort()).sync();
            channel = f.channel();
            channel.closeFuture().sync();
        } catch (InterruptedException e) {
            e.printStackTrace();
        } finally {
            bossGroup.shutdownGracefully();
            workerGroup.shutdownGracefully();
        }
    }

}

