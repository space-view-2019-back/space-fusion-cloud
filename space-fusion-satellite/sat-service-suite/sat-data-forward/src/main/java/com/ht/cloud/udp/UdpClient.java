package com.ht.cloud.udp;

import com.ht.cloud.model.vo.UdpConfig;
import io.netty.bootstrap.Bootstrap;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelOption;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.EventLoopGroup;
import io.netty.util.concurrent.EventExecutorGroup;
import io.netty.util.concurrent.DefaultEventExecutorGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.nio.NioDatagramChannel;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class UdpClient {

    private UdpConfig udpConfig;

    public UdpClient(UdpConfig udpConfig) {
        super();
        this.udpConfig = udpConfig;
    }

    public void start() {
        new Thread() {
            @Override
            public void run() {
                try {
                    startClient();
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }.start();
    }

    private void startClient() {
        log.info("UDP {} 服务端启动", udpConfig.getServerPort());
        EventLoopGroup group = new NioEventLoopGroup();
        // 独立业务线程组，将Handler业务逻辑从NIO I/O线程中分离，避免阻塞导致UDP丢包
        EventExecutorGroup businessGroup = new DefaultEventExecutorGroup(4);
        try {
            Bootstrap b = new Bootstrap();
            b.group(group)
                    .channel(NioDatagramChannel.class)
                    .option(ChannelOption.SO_BROADCAST, true)
                    // 增大OS接收缓冲区至1MB，防止应用层短暂延迟时OS层面UDP包溢出丢弃
                    .option(ChannelOption.SO_RCVBUF, 1024 * 1024)
                    .option(ChannelOption.SO_SNDBUF, 65535)
                    .handler(new ChannelInitializer<NioDatagramChannel>() {
                        @Override
                        public void initChannel(NioDatagramChannel ch) throws Exception {
                            ChannelPipeline pipeline = ch.pipeline();
                            // Handler在独立businessGroup上执行，NIO线程只负责读取datagram
                            pipeline.addLast(businessGroup, new UdpClientHandler(udpConfig));
                        }
                    });
            b.bind(udpConfig.getServerPort()).sync().channel().closeFuture().await();
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            businessGroup.shutdownGracefully();
            group.shutdownGracefully();
        }
    }

}