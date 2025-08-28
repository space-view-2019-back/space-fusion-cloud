package com.ht.cloud.model.vo.provider;

import cn.hutool.core.util.StrUtil;
import com.ht.cloud.enums.InformationTypeEnum;
import com.ht.cloud.model.vo.ReceiveTcpConfig;
import com.ht.cloud.model.vo.TcpConfigDetail;
import com.ht.cloud.tcp.client.NettyMessage;
import com.ht.cloud.util.HexUtil;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
public class SatProvider extends BaseProvider {

    public SatProvider(ReceiveTcpConfig receiveTcpConfig) {
        super();
        this.receiveTcpConfig = receiveTcpConfig;
        loadProviderConfig(receiveTcpConfig);
        initSatelliteMapMap();
    }

    @Override
    public NettyMessage parseHexDataMessage(String hexData) {
        NettyMessage msg = new NettyMessage();
        msg.setTcpInfo(receiveTcpConfig.getClientInfo());
        msg.getLogBuffer().append(msg.getTcpInfo());

        String satelliteHex = transBitValue(StrUtil.subWithLength(hexData, satelliteConfig.getCodeOffset(), satelliteConfig.getCodeLength()));
        msg.setSatelliteHex(satelliteHex);
        msg.setConfigDetail(satelliteMap.get(satelliteHex));

        String infoTypeHex = transBitValue(
                StrUtil.subWithLength(hexData, infoTypeConfig.getCodeOffset(), infoTypeConfig.getCodeLength()));
        msg.setInfoType(infoTypeHex);
        ProviderInfoType proInfo = hexInfoTypeMap.get(infoTypeHex);
        if (null == proInfo) {
            // log.error("数据格式错误，请检查！！！ 消息类型#{} 数据内容#{}", infoTypeHex, hexData);
            return null;
        }
        InformationTypeEnum typeEnum = InformationTypeEnum.getEnum(proInfo.getType());
        msg.setTypeEnum(typeEnum);
        msg.getLogBuffer().append(String.format(LOG_FMT, infoTypeConfig.getName(), infoTypeHex, typeEnum.getDesc()));

        String dataLengthHex = transBitValue(
                StrUtil.subWithLength(hexData, dataLengthConfig.getCodeOffset(), dataLengthConfig.getCodeLength()));
        Integer dataLength = Integer.valueOf(dataLengthHex, 16);
        msg.setDataLength(dataLength);
        msg.getLogBuffer().append(String.format(LOG_FMT, dataLengthConfig.getName(), dataLengthHex, dataLength));

        String sendTarHex =
                transBitValue(StrUtil.subWithLength(hexData, sendTarConfig.getCodeOffset(), sendTarConfig.getCodeLength()));
        msg.setSendTar(sendTarHex);
        msg.getLogBuffer().append(String.format(LOG_FMT, sendTarConfig.getName(), sendTarHex, sendTarHex));

        String sendSrcHex =
                transBitValue(StrUtil.subWithLength(hexData, sendSrcConfig.getCodeOffset(), sendSrcConfig.getCodeLength()));
        msg.setSendSrc(sendSrcHex);
        msg.getLogBuffer().append(String.format(LOG_FMT, sendSrcConfig.getName(), sendSrcHex, sendSrcHex));

        String dateHex = transBitValue(StrUtil.subWithLength(hexData, dateConfig.getCodeOffset(), dateConfig.getCodeLength()));
        msg.setDate(dateHex);
        msg.getLogBuffer().append(String.format(LOG_FMT, dateConfig.getName(), dateHex, dateHex));

        String timeHex = transBitValue(StrUtil.subWithLength(hexData, timeConfig.getCodeOffset(), timeConfig.getCodeLength()));
        msg.setTime(timeHex);
        msg.getLogBuffer().append(String.format(LOG_FMT, timeConfig.getName(), timeHex, timeHex));

        String pckageSeqHex = transBitValue(
                StrUtil.subWithLength(hexData, packageSeqConfig.getCodeOffset(), packageSeqConfig.getCodeLength()));
        msg.setPackageSeq(pckageSeqHex);
        msg.getLogBuffer().append(String.format(LOG_FMT, packageSeqConfig.getName(), pckageSeqHex, pckageSeqHex));
        return msg;
    }

    @Override
    public String generateHeartBeatData(TcpConfigDetail configDetail) {
        /* 心跳信息格式 */
        LocalDateTime now = LocalDateTime.now();
        StringBuffer telemetryHexData = new StringBuffer(); // 小环结果1字节
        telemetryHexData.append(transBitValue(getTodaySumMinutesHex(now, timeConfig.getCodeLength())));// 时间4字节
        String satHex = configDetail.getSatCode();
        return generateData(satHex, "21520001", InformationTypeEnum.HEARTBEAT, telemetryHexData.toString(), now, false);
    }

    private String generateData(String satHex, String tarHex, InformationTypeEnum typeEnum, String telemetryData, LocalDateTime now, Boolean needEncrypt) {
        StringBuffer dataBlock = new StringBuffer();
        // XT要求保留
        if (versionConfig != null) {
            dataBlock.append(transBitValue(versionConfig.getHandleDetail()));
        }
        // 卫星标识
        dataBlock.append(transBitValue(satHex));
        // 信源地址
        dataBlock.append(transBitValue("00000001"));
        // 目标地址
        dataBlock.append(transBitValue(tarHex));
        // 数据标志
        dataBlock.append(transBitValue(infoTypeMap.get(typeEnum.getCode())));
        // 包序号
        dataBlock.append(transBitValue(HexUtil.toFixedLengthHexString(getPackageSequence(), packageSeqConfig.getCodeLength())));
        // 天链要求保留
        if (reserveConfig != null) {
            dataBlock.append(transBitValue(reserveConfig.getHandleDetail()));
        }
        // 日期
        dataBlock.append(transBitValue(getTodaySumDateHex(now, dateConfig.getCodeLength())));
        // 时间
        dataBlock.append(transBitValue(getTodaySumMinutesHex(now, timeConfig.getCodeLength())));

        Integer dataLength = telemetryData.length() >> 1;
        // 数据域长度
        dataBlock.append(transBitValue(HexUtil.toFixedLengthHexString(dataLength.longValue(), dataLengthConfig.getCodeLength())));
        // 数据域
        dataBlock.append(needEncrypt ? transData(telemetryData) : telemetryData);
        return dataBlock.toString();
    }

    private String transData(String val) {
        return val;
    }

    @Override
    public void parseDataContent(String headData, NettyMessage msg, String hexData) {
        ProviderInfoType proInfo = hexInfoTypeMap.get(msg.getInfoType());
        List<BProviderFrameConfig> infoTypeConfig = proInfo.getHandle();
        switch (msg.getTypeEnum()) {
            case TELEMETRY:
            case TELEMETRY_PLAYBACK:
                for (BProviderFrameConfig providerConfig : infoTypeConfig) {
                    if (providerConfig.getCodeLength() != -1) {
                        String valHex = StrUtil.subWithLength(hexData, providerConfig.getCodeOffset(),
                                providerConfig.getCodeLength());
                        msg.getLogBuffer().append(String.format(LOG_FMT, providerConfig.getName(), valHex, valHex));
                    } else {
                        int telEndIndex = hexData.length() - providerConfig.getCodeOffset();
                        String telHexData = StrUtil.subWithLength(hexData, providerConfig.getCodeOffset(), telEndIndex);
                        msg.setTelemetryData(telHexData);
                    }
                }
                break;
            default:
                // 其他的先不处理
                break;
        }
    }

}
