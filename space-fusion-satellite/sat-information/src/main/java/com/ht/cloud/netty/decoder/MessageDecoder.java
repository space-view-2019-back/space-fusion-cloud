package com.ht.cloud.netty.decoder;

import com.ht.cloud.factory.provider.SatProvider;
import com.ht.cloud.model.entity.BProviderTcp;
import com.ht.cloud.model.enums.InformationTypeEnum;
import com.ht.cloud.model.enums.ProviderTcpTypeEnum;
import com.ht.cloud.model.vo.NettyMessage;
import com.ht.cloud.utils.ByteUtil;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.LengthFieldBasedFrameDecoder;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;

@Slf4j
public class MessageDecoder extends LengthFieldBasedFrameDecoder {

    private SatProvider satProvider = null;

    // 头部信息的大小
    private int headerSize = 0;

    private String msgHdr;

    public MessageDecoder(BProviderTcp providerTcp) {
        super(1024 * 20, 0, 0);
        satProvider = new SatProvider(providerTcp);
        headerSize = (satProvider.getDataLengthConfig().getCodeOffset() + satProvider.getDataLengthConfig().getCodeLength()) / 2;
        msgHdr = providerTcp.getTcpDesc();
    }

    @Override
    protected NettyMessage decode(ChannelHandlerContext ctx, ByteBuf in) throws Exception {
        if (ObjectUtils.isEmpty(in)) {
            log.error("Buffer is null");
            return null;
        }
        int curLength = in.readableBytes();
        if (curLength <= headerSize) {
            // log.error("{} 头部长度不够{}，当前长度：{}，等待信息填充",msgHdr,headerSize,curLength);
            return null;
        }
        if (satProvider.getIsSourceData()
                && ProviderTcpTypeEnum.RECEIVE_DATA_TRANS.equals(satProvider.getProviderTcp().getType())) {
            byte[] sourceByte = new byte[curLength];
            in.readBytes(sourceByte);
            return satProvider.sourceDataTrans(sourceByte);
        }
        in.markReaderIndex();
        byte[] dst = new byte[headerSize];
        in.readBytes(dst);
        String hexData = ByteUtil.toHex(dst);
        NettyMessage msg = satProvider.parseHexDataMessage(hexData);
        // 解析出错，直接丢掉其他数据域
        if (ObjectUtils.isEmpty(msg)) {
            // log.error("{} 错误数据，直接丢弃{}",msgHdr,hexData);
            return null;
        }
        int dataLength = msg.getDataLength();
        // 数据域长度不够，标记等待再次读取
        curLength = in.readableBytes();
        if (curLength < dataLength) {
            // log.error("{} 数据域长度不够{}，当前长度：{}，标记..",msgHdr,dataLength,curLength);
            in.resetReaderIndex();
            return null;
        }
        byte[] data = new byte[dataLength];
        in.readBytes(data);
        /* 前面把字节读取出来，然后确定数据是否放行，避免数据污染*/
        if (ObjectUtils.isEmpty(msg.getSatellite())) {
            if (!InformationTypeEnum.HEARTBEAT.equals(msg.getTypeEnum())) {
                log.info("【{}】{}【{}】被屏蔽,放行列表 {}", msgHdr, msg.getSatelliteHex(), msg.getTypeEnum().getDesc(), satProvider.getProviderTcp().getSatelliteMap().keySet());
            }
            return null;
        }
        switch (msg.getTypeEnum()) {
            /* 心跳直接过滤掉 */
            case HEARTBEAT:
//                log.info("{} 解析信息：{}", msg.getSatellite().getCnName(), msg.getLogBuffer().toString());
                return null;
            case ACK:
            case INSTRUCTION:
            case INSTRUCTION_AOS:
            case SMALL_COMPARE:
            case TELEMETRY_PLAYBACK:
            case TELEMETRY:
            case TELEMETRY_AOS:
            case DATA_TRANS:
                try {
                    log.info("{} 解析信息：{}", msg.getSatellite().getCnName(), msg.getLogBuffer().toString());
                } catch (Exception e) {
                    log.info("{} 解析信息：{}", msg.getLogBuffer().toString());
                }
                satProvider.parseDataContent(hexData, msg, ByteUtil.toHex(data));
                break;
            default:
                return null;
        }
        return msg;
    }
}