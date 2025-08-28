package com.ht.cloud.udp;

import com.ht.cloud.model.bo.CxwTcpConfig;
import com.ht.cloud.utils.ByteUtil;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.channel.socket.DatagramPacket;
import lombok.extern.slf4j.Slf4j;

import java.net.InetSocketAddress;
import java.nio.charset.Charset;

@Slf4j
public class UdpClientHandler extends SimpleChannelInboundHandler<DatagramPacket> {

    // 头部信息的大小
    private int headerSize = 28;
    private CxwTcpConfig udpConfig;

    private UdpClient udpClient;

    public UdpClientHandler(UdpClient udpClient, CxwTcpConfig udpConfig) {
        super();
        this.udpClient = udpClient;
        this.udpConfig = udpConfig;
    }

    @Override
    public void userEventTriggered(ChannelHandlerContext ctx, Object evt) throws Exception {
//        if (evt instanceof IdleStateEvent) {
//            /* 发送心跳包 */
//            IdleState state = ((IdleStateEvent) evt).state();
//            if (IdleState.WRITER_IDLE.equals(state)) {
//                writerData(ctx);
//            }
//        } else {
//            super.userEventTriggered(ctx, evt);
//        }
    }

    private String getClientName(ChannelHandlerContext ctx) {
        return ctx.channel().toString();
    }


    @Override
    public void channelActive(ChannelHandlerContext ctx) throws Exception {
        String clientName = getClientName(ctx);
        log.info("channelInactive {} ", clientName);
        udpClient.removeChannel(clientName);
        super.channelInactive(ctx);
    }

    private void writerData(ChannelHandlerContext ctx) {
        ctx.writeAndFlush(new DatagramPacket(Unpooled.copiedBuffer("22", Charset.forName("UTF-8")), new InetSocketAddress("127.0.0.1", 10098)));
    }

    @Override
    protected void channelRead0(ChannelHandlerContext channelHandlerContext, DatagramPacket datagramPacket) {
        ByteBuf buf = datagramPacket.content();
        int len = buf.readableBytes();
        byte[] data = new byte[len];
        buf.readBytes(data);
        String hexData = ByteUtil.toHex(data);
        log.info("接收到数据{}", hexData);
    }

}