package com.ht.cloud.netty.server;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.constant.SatInfoGlobalConstant;
import com.ht.cloud.factory.netty.NettyServerFactory;
import com.ht.cloud.model.entity.BProviderTcp;
import com.ht.cloud.netty.handler.AsciiStringHandler;
import com.ht.cloud.utils.ServiceUtil;
import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.*;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import io.netty.handler.codec.string.StringDecoder;
import io.netty.handler.codec.string.StringEncoder;
import io.netty.handler.timeout.IdleStateHandler;
import lombok.extern.slf4j.Slf4j;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

@Slf4j
public class AsciiNettyServer {

    private Channel channel;

    private BProviderTcp serverInfo;

    private EventLoopGroup bossGroup;

    private EventLoopGroup workerGroup;

    public AsciiNettyServer(BProviderTcp serverInfo) {
        super();
        this.serverInfo = serverInfo;
        // 统一从缓存中获取，避免赛值
        serverInfo.setProvider(ServiceUtil.instance.getProviderMap().get(serverInfo.getProviderId()));
    }


    public void close() {
        log.info("{} Ascii服务关闭。。", serverInfo.getName());
        if (ObjectUtil.isNotNull(channel)) {
            this.channel.close();
            this.bossGroup.shutdownGracefully();
            this.workerGroup.shutdownGracefully();
            NettyServerFactory.removeServer(serverInfo.getId());
            ServiceUtil.instance.getTcpProviderMap().remove(serverInfo.getTcpDesc());
        }
    }


    public void start() {
        new Thread(() -> {
            log.info("{} Ascii服务启动 {}", serverInfo.getProviderId(),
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
                        // ASCII 编解码
                        pipeline.addLast(new StringDecoder(StandardCharsets.UTF_8));
                        pipeline.addLast(new StringEncoder(StandardCharsets.UTF_8));
                        pipeline.addLast(
                                new IdleStateHandler(SatInfoGlobalConstant.PLAN_END_JUDGEMENT_TIME, 5, 0, TimeUnit.SECONDS));
                        pipeline.addLast("handler", new AsciiStringHandler());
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