package com.ht.cloud.tcp.client.receive;


import com.ht.cloud.tcp.client.NettyClient;
import com.ht.cloud.tcp.client.NettyMessage;
import com.ht.cloud.util.HexUtil;
import com.ht.cloud.util.TcpDataUtil;
import io.netty.channel.ChannelHandlerContext;
import io.netty.util.ReferenceCountUtil;
import lombok.extern.slf4j.Slf4j;

/**
 * @program: SatManager
 * @description: 京师一号遥测接收解析客户端
 * @author: JiachengLai
 * @create: 2020-01-14
 **/
@Slf4j
public class TelemetryReceiveHandler extends BaseHandler {
    public TelemetryReceiveHandler(NettyClient client) {
        super(client);
    }

    @Override
    public void channelRead0(ChannelHandlerContext ctx, NettyMessage msg) {
        switch (msg.getTypeEnum()) {
            case HEARTBEAT:
            case SMALL_COMPARE:
            case DATA_TRANS:
            case ACK:
                return;
            default:
                break;
        }
        String sendMsg = TcpDataUtil.generateCsUdpData(msg);
        log.info("{} 推送数据==》》 {}", msg.getConfigDetail().getName(), msg.getSendSrc());
        client.getReceiveConfig().getUdpConfig().forEach(item -> {
            TcpDataUtil.udpServer.sendMessage(item.getHost(), item.getPort(), HexUtil.hexToBytes(sendMsg));
        });
        /* 释放资源 */
        ReferenceCountUtil.release(msg);
    }

}