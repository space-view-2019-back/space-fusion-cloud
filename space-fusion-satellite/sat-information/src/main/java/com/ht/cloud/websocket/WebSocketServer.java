package com.ht.cloud.websocket;

import com.ht.cloud.factory.netty.WebSocketFactory;
import com.ht.cloud.model.entity.BProviderTcp;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelOption;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import io.netty.handler.logging.LogLevel;
import io.netty.handler.logging.LoggingHandler;
import lombok.extern.slf4j.Slf4j;

import java.net.InetSocketAddress;

@Slf4j
public class WebSocketServer {

    private BProviderTcp serverInfo;

    private Channel channel;

    private EventLoopGroup bossGroup;

    private EventLoopGroup workerGroup;

    public WebSocketServer(BProviderTcp serverInfo) {
        super();
        this.serverInfo = serverInfo;
    }

    public void close() {
        log.info("WebSocketServer服务关闭...");
        this.channel.close();
        this.bossGroup.shutdownGracefully();
        this.workerGroup.shutdownGracefully();
        WebSocketFactory.removeServer(serverInfo.getId());
    }

    public void start() {
        WebSocketFactory.putServer(serverInfo.getId(), this);
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            log.info("WebSocketServer 启动，端口号{}", serverInfo.getPort());
            this.bossGroup = new NioEventLoopGroup();
            this.workerGroup = new NioEventLoopGroup();
            try {
                ServerBootstrap serverBootstrap = new ServerBootstrap();
                serverBootstrap.group(bossGroup, workerGroup).channel(NioServerSocketChannel.class)
                        .handler(new LoggingHandler(LogLevel.ERROR))
                        .childHandler(new WebSocketChannelInitializer());
                // 通过NoDelay禁用Nagle,使消息立即发出去，不用等待到一定的数据量才发出去
                serverBootstrap.option(ChannelOption.TCP_NODELAY, true);
                // 保持长连接状态
                serverBootstrap.childOption(ChannelOption.SO_KEEPALIVE, true);
                ChannelFuture channelFuture = serverBootstrap.bind(new InetSocketAddress(serverInfo.getPort())).sync();
                channel = channelFuture.channel();
                channel.closeFuture().sync();
            } catch (Exception e) {
                log.error(e.getMessage(), e);
            } finally {
                bossGroup.shutdownGracefully();
                workerGroup.shutdownGracefully();
            }
        });
    }
}
