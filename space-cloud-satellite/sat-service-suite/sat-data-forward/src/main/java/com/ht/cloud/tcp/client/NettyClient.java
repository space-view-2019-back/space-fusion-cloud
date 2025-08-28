package com.ht.cloud.tcp.client;


import cn.hutool.core.util.StrUtil;
import com.ht.cloud.config.ReceiveConfig;
import com.ht.cloud.model.vo.ReceiveTcpConfig;
import com.ht.cloud.model.vo.provider.SatProvider;
import com.ht.cloud.util.HexUtil;
import io.netty.bootstrap.Bootstrap;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.*;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.nio.NioSocketChannel;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.TimeUnit;

/**
 * @program: SatManager
 * @description:
 * @author: JiachengLai
 * @create: 2020-01-14
 **/
@Slf4j
@Getter
public class NettyClient {

    private Channel channel;
    private Bootstrap bootstrap;
    private ChannelHandler handler;
    private EventLoopGroup workerGroup;
    private String clientDesc;

    private boolean isConnectInterrupted = false;
    private int connectFailTimes = 0;
    private int connectDelayTimes = 100;
    /*  分钟*秒数 */
    private int connectFailMaxTimes = 5 * 60 * 10;
    private ReceiveTcpConfig receiveTcpConfig;
    private ReceiveConfig receiveConfig;
    private SatProvider providerFactory;

    public NettyClient(ReceiveConfig receiveConfig) {
        this.receiveConfig = receiveConfig;
        this.receiveTcpConfig = receiveConfig.getTcpConfig();
        this.clientDesc = receiveTcpConfig.getClientInfo();
        providerFactory = new SatProvider(receiveTcpConfig);
        log.info("创建Client>>>>>>> {}", this.clientDesc);
    }

    public void connect() {
        setHandler(new NettyClientInitialize(this));
        this.workerGroup = new NioEventLoopGroup();
        try {
            bootstrap = new Bootstrap();
            bootstrap.option(ChannelOption.SO_KEEPALIVE, true).group(workerGroup).channel(NioSocketChannel.class).handler(handler);
            this.doConnect();
        } catch (Exception e) {
            log.error(clientDesc + "msg", e);
        }
    }

    public void close() {
        log.info("#{}服务关闭", clientDesc);
        try {
            channel.close();
            channel.closeFuture();
            channel.eventLoop().shutdownGracefully();
            workerGroup.shutdownGracefully();
        } catch (Exception e) {
            log.info(clientDesc + " 服务关闭 异常", e);
        }
    }


    /**
     * 先断线后重连
     */
    public void reconnect() {
        /* 断线后自动会去调用 channelInactive 方法断线重连 */
        this.channel.disconnect();
    }


    /**
     * 发送数据
     */
    public void sendData(String msg) {
        if (StrUtil.isBlank(msg)) {
            return;
        }
        ByteBuf buf = Unpooled.buffer();// netty需要用ByteBuf传输
        buf.writeBytes(HexUtil.hexToBytes(msg));
        channel.writeAndFlush(buf);
    }

    /**
     * 服务器连接与断线重连
     */
    public void doConnect() {
        if (channel != null && channel.isActive()) {
            return;
        }
        ChannelFuture channelFuture = bootstrap.connect(receiveTcpConfig.getHost(), receiveTcpConfig.getPort());
        channelFuture.addListener((ChannelFutureListener) futureListener -> {
            if (channelFuture.isSuccess()) {
                this.channel = futureListener.channel();
                log.debug("{} 脚本链接==>>>", clientDesc);
                this.onConnectSuccess();
            } else {
                log.debug("{}【服务器】连接失败，100毫秒后自动重连", clientDesc);
                this.onConnectFail();
                futureListener.channel().eventLoop().schedule(() -> this.doConnect(), connectDelayTimes, TimeUnit.MILLISECONDS);
            }
        });
    }

    protected void onConnectSuccess() {
        log.info("{} 成功与服务器连接", clientDesc);
        this.isConnectInterrupted = false;
    }

    protected void onConnectFail() {
        connectFailTimes++;
        // 首次连接失败 或者连接次数超过最大次数，仍未连接成功，报警写日志
        if (!isConnectInterrupted || connectFailTimes > connectFailMaxTimes) {
            connectFailTimes = 0;
            log.info("##{}尝试连接次数{}", clientDesc, connectFailTimes);
        }
        this.isConnectInterrupted = true;
    }

    public void setHandler(ChannelHandler handler) {
        this.handler = handler;
    }
}
