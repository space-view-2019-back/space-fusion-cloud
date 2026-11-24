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
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.channel.socket.DatagramPacket;
import io.netty.handler.timeout.IdleState;
import io.netty.handler.timeout.IdleStateEvent;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class UdpClientHandler extends SimpleChannelInboundHandler<DatagramPacket> {

    // 头部信息的大小（hex字符数，对应14字节原始数据）
    private int headerSize = 28;
    // 解析所需的最大偏移（hex字符数）：星时重置标志位于33-34B，即偏移64~68
    private int maxParseOffset = 68;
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
//        ctx.writeAndFlush(new DatagramPacket(Unpooled.copiedBuffer("22", Charset.forName("UTF-8")), new InetSocketAddress("127.0.0.1", 10098)));
    }

    private static String resetTimeWeekHex = "0201";

    @Override
    protected void channelRead0(ChannelHandlerContext channelHandlerContext, DatagramPacket datagramPacket) {
        ByteBuf buf = datagramPacket.content();
        int len = buf.readableBytes();
        byte[] data = new byte[len];
        buf.readBytes(data);
        String hexData = HexUtil.bytesToHex(data);
        if (hexData.length() < this.headerSize) {
            log.error("数据错误，包长度不足{}字符", this.headerSize);
            return;
        }
        // 星时重置标志解析到偏移68，包长不足直接丢弃，避免越界
        if (hexData.length() < this.maxParseOffset) {
            log.error("数据错误，包长度不足{}字符，无法解析星时重置标志", this.maxParseOffset);
            return;
        }
        String dataType = hexData.substring(8, 16);
        if (!this.filterDataType.equals(dataType)) {
            log.error("{} 错误数据，直接丢弃{}", this.filterDataType, dataType);
            return;
        }
        String catalogNumber = hexData.substring(0, 8);
        String dataChannel = hexData.substring(44, 46);  //01:S频道, 06:X频道
        String liveMark = hexData.substring(46, 48);   // 00 实时  01延时
        String packageData = hexData.substring(56) + dataChannel + liveMark;

        NettyTcpServer server = CacheUtil.getServerMap().get(catalogNumber);
        // 找到对应的服务端
        if (ObjectUtil.isNotEmpty(server)) {
            if (!CacheUtil.isFrameExist(catalogNumber, packageData)) {
                // 格式封装
                TcpConfigDetail configDetail = server.getSatCodeMap().get(catalogNumber);
                String tcpData = TcpDataUtil.generateDfhTcpData(configDetail.getSatCode(), packageData);
                if ("00".equals(liveMark)) {
                    // 实时数据：直接推送
                    server.writeMsg(configDetail, tcpData);
                    CacheUtil.writeFrame(catalogNumber, StrUtil.EMPTY);
                } else {
                    String timeWeek = hexData.substring(64, 68);   //33-34B
                    //判断是否星时重置
                   if( resetTimeWeekHex.equals(timeWeek)){
                       // 替换为实时标志，进行推送
                       String transData = transLiveData(tcpData);
                       server.writeMsg(configDetail, transData);
                       CacheUtil.writeFrame(catalogNumber, StrUtil.EMPTY);
                   } else {
                        // 缓存延时帧，等待批量推送
                        CacheUtil.writeFrame(catalogNumber, tcpData);
                    }
                }
                // 日志异步入队，不再阻塞当前线程
                if (this.isWriteLog) {
                    CacheUtil.writeLog(this.udpConfig.getLogPath(), tcpData);
                }
            }
        }
//                else {
//                    log.info("{} ERROR TCP CODE ==> {}", catalogNumber, CacheUtil.getServerMap().keySet());
//                }
    }

    private static String transLiveData(String tcpData){
        return tcpData.substring(0, tcpData.length() - 1) + "0";
    }

}