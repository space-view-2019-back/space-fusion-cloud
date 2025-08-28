package com.ht.cloud.udp;

import com.ht.cloud.model.bo.CxwTcpConfig;
import com.ht.cloud.utils.ServiceUtil;
import io.netty.bootstrap.Bootstrap;
import io.netty.buffer.Unpooled;
import io.netty.channel.*;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.DatagramPacket;
import io.netty.channel.socket.nio.NioDatagramChannel;
import lombok.extern.slf4j.Slf4j;

import java.net.InetSocketAddress;
import java.nio.charset.Charset;
import java.util.HashMap;
import java.util.Map;

@Slf4j
public class UdpClient {

    private CxwTcpConfig udpConfig;
    // 维护设备连接的map 用于推送消息
    private Map<String, Channel> channelMap = new HashMap<>();
    private Channel channelFuture;

    public UdpClient(CxwTcpConfig udpConfig) {
        super();
        this.udpConfig = udpConfig;
    }

    public synchronized void setChannel(String name, Channel channel) {
        this.channelMap.put(name, channel);
    }

    public synchronized void removeChannel(String name) {
        this.channelMap.remove(name);
    }

    // 发送消息给下游设备
    public void writeMsg(String sendData) {
//        log.info("推送数据 {}",sendData);
        channelFuture.writeAndFlush(new DatagramPacket(Unpooled.copiedBuffer(sendData, Charset.forName("UTF-8"))
                , new InetSocketAddress(udpConfig.getSendHost(), udpConfig.getSendPort())));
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
        log.info("UDP {} 服务端启动", udpConfig.getSendPort());
        EventLoopGroup group = new NioEventLoopGroup();
        try {
            Bootstrap b = new Bootstrap();
            UdpClient udpClient = this;
            ServiceUtil.setUdpClient(udpClient);
            b.group(group)
                    .channel(NioDatagramChannel.class)
                    .option(ChannelOption.SO_BROADCAST, true)
                    .handler(new ChannelInitializer<NioDatagramChannel>() {
                        @Override
                        public void initChannel(NioDatagramChannel ch) throws Exception {
                            ChannelPipeline pipeline = ch.pipeline();
                            pipeline.addLast(new UdpClientHandler(udpClient, udpConfig));
                        }
                    });
            this.channelFuture = b.bind(udpConfig.getSendPort()).sync().channel();
            channelFuture.closeFuture().await();
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            group.shutdownGracefully();// 优雅退出
        }
    }
}