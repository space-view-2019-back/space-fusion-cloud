package com.ht.cloud.tcp;

import com.ht.cloud.util.ByteUtil;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.channel.socket.DatagramPacket;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class TcpServerHandler extends SimpleChannelInboundHandler<DatagramPacket> {

    private NettyTcpServer server;

    public TcpServerHandler(NettyTcpServer server) {
        super();
        this.server = server;
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, DatagramPacket msg) {
        ByteBuf buf = msg.content();
        int len = buf.readableBytes();
        byte[] data = new byte[len];
        buf.readBytes(data);
        log.info("{} 收到数据 {}", server.getTcpConfig().getPort(), ByteUtil.toHex(data));
    }

    private String getClientName(ChannelHandlerContext ctx) {
        return ctx.channel().remoteAddress().toString();
    }

    @Override
    public void channelActive(ChannelHandlerContext ctx) throws Exception {
        String clientName = getClientName(ctx);
        log.info("{} 连接-->>>{}", clientName, server.getTcpConfig().getPort());
        server.setChannel(clientName, ctx.channel());
        super.channelActive(ctx);
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) throws Exception {
        String clientName = getClientName(ctx);
        log.info("channelInactive {} ", clientName);
        server.removeChannel(clientName);
        super.channelInactive(ctx);
    }

}