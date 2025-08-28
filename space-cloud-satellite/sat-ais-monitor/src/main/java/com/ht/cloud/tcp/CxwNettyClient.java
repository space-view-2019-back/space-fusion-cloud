package com.ht.cloud.tcp;

import com.ht.cloud.model.bo.CxwTcpConfig;
import com.ht.cloud.utils.ServiceUtil;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.StrUtil;
import io.netty.bootstrap.Bootstrap;
import io.netty.buffer.Unpooled;
import io.netty.channel.*;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioSocketChannel;
import io.netty.handler.codec.string.StringDecoder;
import io.netty.handler.codec.string.StringEncoder;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.nio.charset.Charset;
import java.util.concurrent.TimeUnit;

@Slf4j
@Data
public class CxwNettyClient {


    private CxwTcpConfig cxwTcpConfig;

    private Channel channel;
    private Bootstrap bootstrap;
    private ChannelHandler handler;
    private EventLoopGroup workerGroup;


    private boolean isConnectInterrupted = false;
    private int connectFailTimes = 0;

    /*  分钟*秒数 */
    private int connectFailMaxTimes = 5 * 60 * 10;

    public CxwNettyClient(CxwTcpConfig cxwTcpConfig) {
        this.cxwTcpConfig = cxwTcpConfig;
        log.info("创建Client>>>>>>> {}", cxwTcpConfig);
        ServiceUtil.instance.setCxwNettyClient(this);
    }

    public void connect() {
        setHandler(new CxwClientHandler(this));
        this.workerGroup = new NioEventLoopGroup();
        CxwNettyClient cxwNettyClient = this;
        try {
            bootstrap = new Bootstrap();
            bootstrap.option(ChannelOption.SO_KEEPALIVE, true).group(workerGroup).channel(NioSocketChannel.class)
                    .handler(new ChannelInitializer<SocketChannel>() {
                        @Override
                        public void initChannel(SocketChannel ch) throws Exception {
                            // 添加编码器和解码器
                            ch.pipeline().addLast(new StringDecoder());
                            ch.pipeline().addLast(new StringEncoder());
                            // 添加自定义的客户端处理器
                            ch.pipeline().addLast(new CxwClientHandler(cxwNettyClient));
                        }
                    });
            this.doConnect();
        } catch (Exception e) {
            log.error(cxwTcpConfig.toString(), e);
        }
    }

    /**
     * 发送数据
     */
    public void sendData(String sendData) {
        if (StrUtil.isBlank(sendData)) {
            return;
        }
        if (!channel.isActive()) {
            throw new InvalidParamException("TCP关闭");
        }
        channel.writeAndFlush(Unpooled.copiedBuffer(sendData, Charset.forName("UTF-8")));

    }

    /**
     * 服务器连接与断线重连
     */
    public void doConnect() {
        if (channel != null && channel.isActive()) {
            return;
        }
        ChannelFuture channelFuture = bootstrap.connect(cxwTcpConfig.getSendHost(), cxwTcpConfig.getSendPort());
        channelFuture.addListener((ChannelFutureListener) futureListener -> {
            if (channelFuture.isSuccess()) {
                this.channel = futureListener.channel();
                log.info("脚本链接==>>> {} ", cxwTcpConfig);
                this.onConnectSuccess();
            } else {
                this.onConnectFail();
//                ThreadUtil.safeSleep(1000);
//                doConnect();
                channel.eventLoop().schedule(() -> doConnect(), 100, TimeUnit.MILLISECONDS);
            }
        });
    }

    protected void onConnectSuccess() {
        log.info("成功与服务器连接: {}", cxwTcpConfig);
        /* 若为一定时间未收到消息程序自动与服务器断开重连则不提示消息 */
        this.isConnectInterrupted = false;
    }

    protected void onConnectFail() {
        connectFailTimes++;
        // 首次连接失败 或者连接次数超过最大次数，仍未连接成功，报警写日志
        if (!isConnectInterrupted
                || connectFailTimes > connectFailMaxTimes) {
//            DingTalkMessage dingTalkMsg = new DingTalkMessage(SystemGlobalConstant.SYS_SATELLITE_ID, cxwTcpConfig.toString(),  "船讯网服务链接异常! ",
//                    DingTalkLogEnum.SERVICE_DISCONNECT.getValue());
//            ServiceUtil.instance.getRocketMQService().asyncSendOrderly(RocketMQGlobalConstant.TOPIC_DING_TALK_MSG.concat(String.valueOf(dingTalkMsg.getSatelliteId())), dingTalkMsg);
            log.info("{}尝试连接次数{}", cxwTcpConfig, connectFailTimes);
            connectFailTimes = 0;
        }
        this.isConnectInterrupted = true;
    }

    public void setHandler(ChannelHandler handler) {
        this.handler = handler;
    }

}
