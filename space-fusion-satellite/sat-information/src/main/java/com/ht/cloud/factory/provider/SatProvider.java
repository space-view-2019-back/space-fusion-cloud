package com.ht.cloud.factory.provider;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.constant.RedisGlobalConstant;
import com.ht.cloud.constant.SatInfoGlobalConstant;
import com.ht.cloud.model.bo.DataTransmissionMessageBO;
import com.ht.cloud.model.bo.InstructionData;
import com.ht.cloud.model.bo.SecretKey;
import com.ht.cloud.model.entity.BProviderFrameConfig;
import com.ht.cloud.model.entity.BProviderTcp;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.enums.*;
import com.ht.cloud.model.vo.NettyMessage;
import com.ht.cloud.model.vo.ProviderInfoType;
import com.ht.cloud.utils.*;
import com.sf.core.model.enums.RadixEnum;
import com.sf.core.utils.*;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Slf4j
public class SatProvider extends BaseProvider {

    @Override
    public NettyMessage parseHexDataMessage(String hexData) {
        NettyMessage msg = new NettyMessage();
        msg.setTcpInfo(provider.getName() + " " + providerTcp.getName() + "【" + providerTcp.getType().getDesc() + "】");
        msg.getLogBuffer().append(msg.getTcpInfo());
        // 直连遥测
        if (getIsSourceData()) {
            if (!hexData.equals(satelliteConfig.getHandleDetail())) {
                return null;
            }
            msg.setSatellite(providerTcp.getLastSatellite());
            msg.setTypeEnum(ProviderTcpTypeEnum.RECEIVE_DATA_TRANS.equals(providerTcp.getType()) ? InformationTypeEnum.DATA_TRANS : InformationTypeEnum.TELEMETRY);
            msg.setSendSrc(provider.getSrcMark());
            msg.setDataLength(Integer.valueOf(dataLengthConfig.getHandleDetail()));
            return msg;
        }
        String satelliteHex = transBitValue(StrUtil.subWithLength(hexData, satelliteConfig.getCodeOffset(), satelliteConfig.getCodeLength()));
        msg.setSatelliteHex(satelliteHex);
        msg.setSatellite(providerTcp.getSatelliteMap().get(satelliteHex));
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
    public InstructionData generateInstructionData(String sendData, BSatellite satellite) {
        // 目标地址,天链使用配置地址，其他使地面站来源地址
        String tarHex = provider.getTarMark();
        InstructionData insData = new InstructionData(tarHex);
        if (getIsSourceData()) {
            // 直连遥测不需要包装，直接发送
            insData.setSendData(sendData);
            return insData;
        }
        if (!provider.getIsUseTarMark()) {
            String statcionKey = String.format(RedisGlobalConstant.STRING_SMC_INFORMATION_RECEIVE_STATION, satellite.getId()).concat("send");
            tarHex = ServiceUtil.instance.getRedisService().get(statcionKey).toString();
        }
        ProviderInfoType proInfo = hexInfoTypeMap.get(infoTypeMap.get(InformationTypeEnum.INSTRUCTION.getCode()));
        /* 遥控信息格式 */
        LocalDateTime now = LocalDateTime.now();
        // 小环结果
        StringBuffer telemetryHexData = new StringBuffer(transBitValue(proInfo.getHandle().get(0).getHandleDetail())); // 小环结果
        // 遥控指令长度
        telemetryHexData.append(transBitValue(HexUtil.toFixedLengthHexString(Long.valueOf(sendData.length() >> 1),
                proInfo.getHandle().get(1).getCodeLength())));
        // 发令日期
        telemetryHexData.append(transBitValue(getTodaySumDateHex(now, proInfo.getHandle().get(2).getCodeLength())));// 发令日期
        // 发令时间
        telemetryHexData.append(transBitValue(proInfo.getHandle().get(3).getHandleDetail()));
        // 遥控指令
        telemetryHexData.append(sendData);
        String satHex = getCatalogNumber(satellite);
        // 指令包装生成
        insData.setSendData(generateData(satHex, tarHex, InformationTypeEnum.INSTRUCTION, telemetryHexData.toString(), now, true));
        return insData;
    }

    @Override
    public String generateHeartBeatData(BSatellite satellite) {
        if (getIsSourceData()) {
            return "11";
        }
        /* 心跳信息格式 */
        LocalDateTime now = LocalDateTime.now();
        StringBuffer telemetryHexData = new StringBuffer(); // 小环结果1字节
        telemetryHexData.append(transBitValue(getTodaySumMinutesHex(now, timeConfig.getCodeLength())));// 时间4字节
        String satHex = provider.getHeartbeatMark();
        // 如果为空，则用卫星两行作为标记
        if (StringUtils.isEmpty(satHex)) {
            satHex = getCatalogNumber(satellite);
        }
        return generateData(satHex, provider.getTarMark(), InformationTypeEnum.HEARTBEAT, telemetryHexData.toString(), now, false);
    }

    @Override
    public String generateTransData(String frameData, BSatellite satellite) {
        /* 心跳信息格式 */
        LocalDateTime now = LocalDateTime.now();
        StringBuffer hexData = new StringBuffer();
        // 传输帧数量
        hexData.append(transBitValue(HexUtil.toFixedLengthHexString(frameData.length() / 2048, 8)));

        List<String> frames = StrUtil.splitByFixLength(frameData, 2048);
        frames.forEach(frame -> {
            // 链路标识
            hexData.append(transBitValue(HexUtil.toFixedLengthHexString(0, 4)));
            /* 时间*/
            hexData.append(transBitValue(HexUtil.toFixedLengthHexString(0, 12)));
            /*质量*/
            hexData.append(transBitValue(HexUtil.toFixedLengthHexString(0, 2))); // 内容
            hexData.append(frame);
        });

        String satHex = provider.getHeartbeatMark();
        // 如果为空，则用卫星两行作为标记
        if (StringUtils.isEmpty(satHex)) {
            satHex = getCatalogNumber(satellite);
        }
        return generateData(satHex, provider.getTarMark(), InformationTypeEnum.DATA_TRANS, hexData.toString(), now, false);
    }

    private byte[] cacheByte = new byte[]{};

    /**
     * 实时数传不支持多星公用
     *
     * @param sourceByte
     * @return
     */
    @Override
    public NettyMessage sourceDataTrans(byte[] sourceByte) {
        NettyMessage nettyMessage = new NettyMessage(InformationTypeEnum.DATA_TRANS, StrUtil.EMPTY, StrUtil.EMPTY, providerTcp.getLastSatellite());
        cacheByte = ArrayUtil.addAll(cacheByte, sourceByte);
        int dataBufLen = cacheByte.length;
        byte[] frameHeader = HexUtil.hexToBytes(satelliteConfig.getHandleDetail());
        int frameHeaderLen = frameHeader.length, endPos = -1;
        int frameLenExceptHeader = Integer.parseInt(dataLengthConfig.getHandleDetail());
        int matchedHeaderCount = 0; // 符合头计数,一个个字节取匹配
        for (int handleIndex = 0; handleIndex < dataBufLen; handleIndex++) {
            /* 如果还在寻找帧头 */
            if (matchedHeaderCount != frameHeaderLen) {
                /* 如果剩余的数据不够存放一个头了，直接数据留给下一帧 */
                if ((dataBufLen - handleIndex) < frameHeaderLen) {
//                    log.info("剩余数据不够存放帧头：{}", ByteUtil.toHex(cacheByte));
                    break;
                }
                /* 帧头匹配 */
                if (cacheByte[handleIndex] == frameHeader[matchedHeaderCount]) {
                    /* 匹配成功+1，直到匹配完全 */
                    matchedHeaderCount++;
                    if (matchedHeaderCount != frameHeaderLen) {
                        continue;
                    }
                } else {
                    /* 但凡匹配失败，置0 */
                    matchedHeaderCount = 0;
                    continue;
                }
            }
            /* 已经找到帧头了，查看剩余长度 */
            int remainingDataLen = dataBufLen - handleIndex;
            if (remainingDataLen >= frameLenExceptHeader) {
                endPos = handleIndex + 1 + frameLenExceptHeader;
                /* 剩余长度足够存放数据域 */
                byte[] receiveDataByte = Arrays.copyOfRange(cacheByte, handleIndex + 1 - frameHeader.length, endPos);
                nettyMessage.getTransDatas().add(DataTransmissionMessageBO.makeFrame(ByteUtil.toHex(receiveDataByte), LocalDateTime.now()));
                handleIndex = handleIndex + frameLenExceptHeader;
                matchedHeaderCount = 0;
                continue;
            }
        }
        if (endPos > 0) {
            if (endPos > cacheByte.length) {
                cacheByte = new byte[]{};
            } else {
                cacheByte = Arrays.copyOfRange(cacheByte, endPos, cacheByte.length);
            }
        }
        return nettyMessage;
    }

    @Override
    public String generateAckData(BSatellite satellite) {
        /* 心跳信息格式 */
        LocalDateTime now = LocalDateTime.now();
        StringBuffer telemetryHexData = new StringBuffer(); // 小环结果1字节
        telemetryHexData.append(transBitValue("CC"));// CC1字节
        String satHex = getCatalogNumber(satellite);
        return generateData(satHex, provider.getTarMark(), InformationTypeEnum.ACK, telemetryHexData.toString(), now, true);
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
        dataBlock.append(transBitValue(provider.getSrcMark()));
        // 目标地址
        dataBlock.append(transBitValue(tarHex));
        // 数据标志
        dataBlock.append(transBitValue(infoTypeMap.get(typeEnum.getCode())));
        // 包序号
        dataBlock.append(
                transBitValue(HexUtil.toFixedLengthHexString(getPackageSequence(), packageSeqConfig.getCodeLength())));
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

    @Override
    public String generateTelemetryDemoData(String telemetryData, BSatellite satellite) {
        LocalDateTime now = LocalDateTime.now();
        StringBuffer telemetryHexData = new StringBuffer();
        telemetryHexData.append("01").append(HexUtil.reverseHex(getTodaySumMinutesHex(now, timeConfig.getCodeLength())))
                .append(telemetryData);
        String satHex = getCatalogNumber(satellite);
        return generateData(satHex, provider.getTarMark(), InformationTypeEnum.TELEMETRY, telemetryHexData.toString(), now, true);
    }

    private String getXorForHex(String telemetryHexData) {
        /**
         * 没有指定密钥，使用自动生成的密钥
         */
        String useSecretKey = SECRECY_KEY;
        if (StrUtil.isEmpty(useSecretKey)) {
            Object keyObj = ServiceUtil.instance.getRedisService().hGet(RedisGlobalConstant.HASH_SMC_INFORMATION_SECRET_KEY_PROVIDER_ID, provider.getId().toString());
            SecretKey keyInfo = JacksonUtil.parseObject(keyObj.toString(), SecretKey.class);
            useSecretKey = keyInfo.getKey();
        }
        String xorInfo = CalculateUtil.xor(telemetryHexData, RadixEnum.HEX, useSecretKey, RadixEnum.HEX, RadixEnum.HEX);
        log.info("加密前信息{} \r\n 使用密钥{}加解密，\r\n 加解密之后的数据为{}", telemetryHexData, useSecretKey, xorInfo);
        return xorInfo;
    }

    private String transData(String val) {
        if (SatInfoGlobalConstant.ENCRYPTION_XORFORHEX.equals(provider.getEncryptionType())) {
            return getXorForHex(val);
        }
        return val;
    }


    public SatProvider(BProviderTcp providerTcp) {
        this(providerTcp, Boolean.TRUE);
    }

    public SatProvider(BProviderTcp providerTcp, boolean cacheCfg) {
        super();
        this.provider = providerTcp.getProvider();
        this.providerTcp = providerTcp;
        loadProviderConfig(provider);
        initSatelliteMap();
        if (cacheCfg) {
            ServiceUtil.instance.getTcpProviderMap().put(providerTcp.getTcpDesc(), this);
        }
    }


    @Override
    public void parseDataContent(String headData, NettyMessage msg, String hexData) {
        if (getIsSourceData()) {
            if (TcpDataTypeEnum.QXSJ.equals(providerTcp.getDataType())) {
                // 数据源长度
                Integer dataLength = Integer.valueOf(hexData.substring(0, 4));
                msg.setTelemetryData(hexData.substring(4, 4 + dataLength));
                return;
            }
            String receiveData = headData + hexData;
            if (ProviderTcpTypeEnum.RECEIVE_DATA_TRANS.equals(providerTcp.getType())) {
                msg.setTransDatas(Arrays.asList(DataTransmissionMessageBO.makeFrame(receiveData, LocalDateTime.now())));
            } else {
                msg.setTelemetryData(headData + hexData);
                log.info("{}直连TCP　{} ", providerTcp.getType().getDesc(), msg.toString());
            }
            return;
        }
        if (!providerTcp.getType().equals(ProviderTcpTypeEnum.RECEIVE_DATA_TRANS.getType())) {
            hexData = transData(hexData);
        }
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
                        if(ObjectUtil.isNotNull(msg.getSatellite().getRegularFrameParseConfig())){
                            /**
                             * 正常遥测帧不做处理
                             * 异常遥测帧，头部追加1ACFFC1D，并移除后4字节
                             * 2022-06-16
                             */
                            String frameRegex = msg.getSatellite().getRegularFrameParseConfig().getFrameRegex();
                            if (!RegexUtil.test(telHexData, frameRegex)) {
                                telHexData = SatInfoGlobalConstant.SPLIT_1ACFFC1D.concat(StrUtil.subWithLength(hexData, providerConfig.getCodeOffset(), telEndIndex - 8));
                            }
                        }
                        msg.setTelemetryData(telHexData);
                    }
                }
                break;
            case ACK:
//            case SMALL_COMPARE:
                BProviderFrameConfig ackConfig = infoTypeConfig.get(0);
                String hexAckData =
                        StrUtil.subWithLength(hexData, ackConfig.getCodeOffset(), ackConfig.getCodeLength());
                msg.setSuccessAck("CC".equals(hexAckData));
                log.info("应答消息==》》{}", String.format(LOG_FMT, ackConfig.getName(), hexAckData, msg.isSuccessAck()));
                break;

            case DATA_TRANS:
                BProviderFrameConfig dataFrameCountCfg = dataTransConfig.get(InformationSubTypeEnum.DATA_FRAME_COUNT.getHandleType());
                BProviderFrameConfig dataFrameDataCfg = dataTransConfig.get(InformationSubTypeEnum.DATA_FRAME_DATA.getHandleType());
//                BProviderFrameConfig   dataFrameQualityCfg = dataTrasnConfig.get(InformationSubTypeEnum.DATA_FRAME_QUALITY.getHandleType());
                int dataTransCount = Integer.valueOf(transBitValue(StrUtil.subWithLength(hexData, dataFrameCountCfg.getCodeOffset(), dataFrameCountCfg.getCodeLength())), 16);
                String calcHexData = hexData.substring(dataFrameCountCfg.getCodeOffset() + dataFrameCountCfg.getCodeLength());
                int dataTransLength = calcHexData.length() / dataTransCount;
                List<DataTransmissionMessageBO> trasDataList = new ArrayList<>();
                for (int index = 0; index < dataTransCount; index++) {
                    int startIndex = dataTransLength * index, endInex = dataTransLength * (index + 1);
                    trasDataList.add(DataTransmissionMessageBO.makeFrame(calcHexData.substring(startIndex + dataFrameDataCfg.getCodeOffset(), endInex), LocalDateTime.now()));
                }
                msg.setTransDatas(trasDataList);
                msg.getLogBuffer().append(String.format(LOG_FMT, "实时数传", "数目", trasDataList.size()));
                break;
            default:
                // 其他的先不处理
                break;
        }
    }

}
