package com.ht.cloud.udp;

import com.ht.cloud.util.TcpDataUtil;
import io.netty.bootstrap.Bootstrap;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.*;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.DatagramPacket;
import io.netty.channel.socket.nio.NioDatagramChannel;
import lombok.extern.slf4j.Slf4j;

import java.net.InetSocketAddress;

@Slf4j
public class UdpServer {
    private final int port;
    private Channel channel;

    public UdpServer(int port) {
        this.port = port;
        TcpDataUtil.udpServer = this;
    }

    public void start() {
        EventLoopGroup group = new NioEventLoopGroup();
        try {
            Bootstrap b = new Bootstrap();
            b.group(group)
                    .channel(NioDatagramChannel.class)
                    .option(ChannelOption.SO_BROADCAST, true)
                    .option(ChannelOption.SO_SNDBUF, 65535)
                    .option(ChannelOption.SO_RCVBUF, 65535)
                    .handler(new ChannelInitializer<NioDatagramChannel>() {
                        @Override
                        protected void initChannel(NioDatagramChannel ch) {
                            ChannelPipeline pipeline = ch.pipeline();
                            pipeline.addLast(new UdpServerHandler());
                        }
                    });

            channel = b.bind(port).sync().channel();
            System.out.println("UDP服务端启动，监听端口：" + port);
            channel.closeFuture().await();
        } catch (Exception e) {
            throw new RuntimeException(e);
        } finally {
            group.shutdownGracefully();
        }
    }

    // 发送消息方法
    public void sendMessage(String host, int port, byte[] data) {
        if (channel != null && channel.isActive()) {
            try {
                ByteBuf buf = Unpooled.copiedBuffer(data);
                DatagramPacket packet = new DatagramPacket(buf, new InetSocketAddress(host, port));
                ChannelFuture future = channel.writeAndFlush(packet);
                future.addListener(new ChannelFutureListener() {
                    @Override
                    public void operationComplete(ChannelFuture future) {
                        if (!future.isSuccess()) {
                            log.error("消息发送失败: ", future.cause());
                        }
                    }
                });
            } catch (Exception e) {
                log.error("发送消息异常: ", e);
            }
        } else {
            log.error("Channel未激活，无法发送消息");
        }
    }

}