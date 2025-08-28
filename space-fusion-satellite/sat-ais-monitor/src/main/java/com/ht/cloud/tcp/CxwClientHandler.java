package com.ht.cloud.tcp;

import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.util.CharsetUtil;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.TimeUnit;

@Slf4j
@Data
@NoArgsConstructor
public class CxwClientHandler extends ChannelInboundHandlerAdapter {

    private CxwNettyClient cxwNettyClient;

    public CxwClientHandler(CxwNettyClient cxwNettyClient) {
        this.cxwNettyClient = cxwNettyClient;
    }

    @Override
    public void channelActive(ChannelHandlerContext ctx) {
        // 当通道激活时，发送一条消息到服务器
        log.info("船讯网【连接】 ==> {}", cxwNettyClient.getCxwTcpConfig().toString());
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) throws Exception {
        log.info("船讯网【断开】 ==> {}", cxwNettyClient.getCxwTcpConfig().toString());
//        final EventLoop eventLoop = ctx.channel().eventLoop();
        ctx.channel().eventLoop().schedule(() -> cxwNettyClient.doConnect(), 100, TimeUnit.MILLISECONDS);
        super.channelInactive(ctx);
    }

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) {
        // 读取服务器返回的消息
        ByteBuf buffer = (ByteBuf) msg;
        log.info("船讯网@@ :" + buffer.toString(CharsetUtil.UTF_8));
        buffer.release();
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        log.error("客户端异常");
        cause.printStackTrace();
        ctx.close();
    }

}
