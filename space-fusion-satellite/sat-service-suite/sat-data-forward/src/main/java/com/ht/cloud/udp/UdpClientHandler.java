package com.ht.cloud.udp;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.ht.cloud.model.vo.TcpConfigDetail;
import com.ht.cloud.model.vo.UdpConfig;
import com.ht.cloud.tcp.NettyTcpServer;
import com.ht.cloud.util.CacheUtil;
import com.ht.cloud.util.HexUtil;
import com.ht.cloud.util.TcpDataUtil;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.channel.socket.DatagramPacket;
import io.netty.handler.timeout.IdleState;
import io.netty.handler.timeout.IdleStateEvent;
import lombok.extern.slf4j.Slf4j;

import java.net.InetSocketAddress;
import java.nio.charset.Charset;

@Slf4j
public class UdpClientHandler extends SimpleChannelInboundHandler<DatagramPacket> {

    // 头部信息的大小
    private int headerSize = 28;
    private UdpConfig udpConfig;
    private boolean isWriteLog;
    private String filterDataType;

    public UdpClientHandler(UdpConfig udpConfig) {
        super();
        this.udpConfig = udpConfig;
        this.isWriteLog = StrUtil.isNotEmpty(udpConfig.getLogPath());
        FileUtil.mkdir(udpConfig.getLogPath());
        this.filterDataType = HexUtil.reverseHex(udpConfig.getDataType());
    }

    @Override
    public void userEventTriggered(ChannelHandlerContext ctx, Object evt) throws Exception {
        if (evt instanceof IdleStateEvent) {
            /* 发送心跳包 */
            IdleState state = ((IdleStateEvent) evt).state();
            if (IdleState.WRITER_IDLE.equals(state)) {
                writerData(ctx);
            }
        } else {
            super.userEventTriggered(ctx, evt);
        }
    }

    @Override
    public void channelActive(ChannelHandlerContext ctx) {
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
        String hexData = HexUtil.bytesToHex(data);
        if (hexData.length() < this.headerSize) {
            log.error("数据错误");
        } else {
            String dataType = hexData.substring(8, 16);
            if (!this.filterDataType.equals(dataType)) {
                log.error("{} 错误数据，直接丢弃{}", this.filterDataType, dataType);
            } else {
                String catalogNumber = hexData.substring(0, 8)
                        //01:S频道, 06:X频道
                        ,dataChannel = hexData.substring(44, 46)
                        // 00 实时  01延时
                        ,liveMark = hexData.substring(46, 48)
                        ,length = hexData.substring(48, 56) ,
                        packageData = hexData.substring(56)
                                +dataChannel+liveMark
                                ;
                NettyTcpServer server = CacheUtil.getServerMap().get(catalogNumber);
                // 找到对应的服务端
                if (ObjectUtil.isNotEmpty(server)) {
                    // CacheUtil.writeLog(this.udpConfig.getLogPath(), "[WLDH]"+hexData);
                    if (!CacheUtil.isFrameExist(catalogNumber, packageData)) {
                        // 格式封装
                        TcpConfigDetail configDetail = server.getSatCodeMap().get(catalogNumber);
                        String tcpData = TcpDataUtil.generateDfhTcpData(configDetail.getSatCode(), packageData);
                        if("00".equals(liveMark) ){
                            server.writeMsg(configDetail, tcpData);
                            CacheUtil.writeFrame(catalogNumber, StrUtil.EMPTY);
                        }else {
                            if(configDetail.isPushDelay()) {
                                //替换为实时标志，进行推送
                                String transData =   tcpData.substring(0, tcpData.length() - 1) + "0";
                                server.writeMsg(configDetail, transData);
                                CacheUtil.writeFrame(catalogNumber, StrUtil.EMPTY);
                            }else{
                                CacheUtil.writeFrame(catalogNumber, tcpData);
                            }
                        }
                        if (this.isWriteLog) {
                            CacheUtil.writeLog(this.udpConfig.getLogPath(), tcpData);
                        }
                    }
                } else {
                    log.info("{} ERROR TCP CODE ==> {}", catalogNumber, CacheUtil.getServerMap().keySet());
                }
            }
        }
    }

}