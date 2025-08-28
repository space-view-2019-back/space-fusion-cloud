package com.ht.cloud.tcp.client.receive;

import com.ht.cloud.tcp.client.NettyClient;
import com.ht.cloud.tcp.client.NettyMessage;
import com.ht.cloud.util.HexUtil;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.EventLoop;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.timeout.IdleState;
import io.netty.handler.timeout.IdleStateEvent;
import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.TimeUnit;

/**
 * @program: SatManager
 * @description:
 * @author: JiachengLai
 * @create: 2020-01-14
 **/
@Slf4j
public abstract class BaseHandler extends SimpleChannelInboundHandler<NettyMessage> {

    protected NettyClient client;
    protected String handlerDesc;
    protected int timeCount;// 30s未发生通信断开重连计时

    public BaseHandler(NettyClient client) {
        this.client = client;
        this.client = client;
        this.handlerDesc = client.getClientDesc();
    }


    @Override
    protected abstract void channelRead0(ChannelHandlerContext ctx, NettyMessage msg);

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        cause.printStackTrace();
    }

    @Override
    public void userEventTriggered(ChannelHandlerContext ctx, Object evt) throws Exception {
        if (evt instanceof IdleStateEvent) {
            /* 发送心跳包 */
            IdleState state = ((IdleStateEvent) evt).state();
            switch (state) {
                case READER_IDLE:
                    this.onReaderIdle(ctx);
                    break;
                case WRITER_IDLE:
                    this.onWriterIdle(ctx);
                    break;
                case ALL_IDLE:
                    this.onAllIdle(ctx);
                    break;
                default:
            }
        } else {
            super.userEventTriggered(ctx, evt);
        }
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) throws Exception {
        // 客户端需要断线重连
        final EventLoop eventLoop = ctx.channel().eventLoop();
        eventLoop.schedule(() -> client.doConnect(), 100, TimeUnit.MILLISECONDS);
        super.channelInactive(ctx);
    }

    protected void onWriterIdle(ChannelHandlerContext ctx) {
        /* 不管多星还是单星，拿第一个星发送心跳*/
        ByteBuf byteBuf = Unpooled.buffer();
        byteBuf.writeBytes(HexUtil.hexToBytes(client.getProviderFactory().generateHeartBeatData(client.getReceiveTcpConfig().getDetailList().getFirst())));
        ctx.writeAndFlush(byteBuf);
    }

    protected void onReaderIdle(ChannelHandlerContext ctx) {
        ++this.timeCount;
        /* 一定时间内没收到消息 直接断线重连 */
        if (this.timeCount == 3) {
            this.client.reconnect();
            this.timeCount = 0;
        }
    }

    protected void onAllIdle(ChannelHandlerContext ctx) {
    }

    public NettyClient getClient() {
        return client;
    }


    public void handlerReceiveData(NettyMessage msg) {
        //@@@@@@@@@@@@@@@@
        System.out.println("msg.getTelemetryData()");


    }
}