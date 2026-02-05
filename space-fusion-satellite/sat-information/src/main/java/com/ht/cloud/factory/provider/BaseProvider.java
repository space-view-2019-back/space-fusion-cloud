package com.ht.cloud.factory.provider;

import cn.hutool.core.date.LocalDateTimeUtil;
import com.baomidou.mybatisplus.annotation.TableField;
import com.ht.cloud.constant.SatRedisGlobalConstant;
import com.ht.cloud.model.bo.InstructionData;
import com.ht.cloud.model.entity.BProvider;
import com.ht.cloud.model.entity.BProviderFrameConfig;
import com.ht.cloud.model.entity.BProviderTcp;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.enums.HandleTypeEnum;
import com.ht.cloud.model.enums.InformationTypeEnum;
import com.ht.cloud.model.enums.TcpDataTypeEnum;
import com.ht.cloud.model.vo.NettyMessage;
import com.ht.cloud.model.vo.ProviderInfoType;
import com.ht.cloud.utils.*;
import com.sf.core.utils.HexUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Getter
@Slf4j
public abstract class BaseProvider {

    protected BProvider provider;

    protected BProviderTcp providerTcp;

    protected Boolean isSourceData = false;

    protected String LOG_FMT = " %s = %s[%s] || ", SECRECY_KEY = null;
    /**
     * 加密方式
     */
    @TableField(exist = false)
    private String encryptionType;

    /* 供应商数据解析基本配置 */
    protected BProviderFrameConfig versionConfig;       // 版本号配置
    protected BProviderFrameConfig satelliteConfig;     // 卫星标识配置
    protected BProviderFrameConfig infoTypeConfig;      // 信息类别配置
    protected BProviderFrameConfig sendSrcConfig;       // 发送方标识
    protected BProviderFrameConfig sendTarConfig;       // 接收方标识
    protected BProviderFrameConfig packageSeqConfig;    // 包序号配置
    protected BProviderFrameConfig dateConfig;          // 日期配置
    protected BProviderFrameConfig timeConfig;          // 时间配置
    protected BProviderFrameConfig dataLengthConfig;     // 数据域长度配置
    protected BProviderFrameConfig reserveConfig;       // 预留字段

    protected Map<String, ProviderInfoType> hexInfoTypeMap = new HashMap<>();   // 十六进制信息类别对应的处理方法
    protected Map<String, String> infoTypeMap = new HashMap<>();                // 信息类别对应的十六进制字符串
    protected Map<Integer, BProviderFrameConfig> dataTransConfig = new HashMap<>();   // 数传配置

    public void loadProviderConfig(BProvider provider) {
        this.provider = provider;
        log.info("{} 使用协议 {} ", providerTcp.getId(), providerTcp.getDataType().getDesc());
        // 无需地面站封装，源数据格式
        if (TcpDataTypeEnum.SOURCE.equals(providerTcp.getDataType())
                || (TcpDataTypeEnum.QXSJ.equals(providerTcp.getDataType()))) {
            isSourceData = true;
            if (StrUtil.isNotBlank(providerTcp.getDataHandle())) {
                String[] handleInfo = providerTcp.getDataHandle().split("_");
                Integer frameLength = Integer.valueOf(handleInfo[1]) - handleInfo[0].length() / 2;
                this.dataLengthConfig = BProviderFrameConfig.builder().codeOffset(0).codeLength(handleInfo[0].length()).handleDetail(String.valueOf(frameLength)).build();
                this.satelliteConfig = BProviderFrameConfig.builder().handleDetail(handleInfo[0]).build();
            }
            return;
        } else if (TcpDataTypeEnum.STATION_SECRECY.equals(providerTcp.getDataType())) {
            log.info("{} 使用加密协议 {} ", providerTcp.getId(), providerTcp.getDataHandle());
            String[] handleInfo = providerTcp.getDataHandle().split("_");
            this.encryptionType = handleInfo[0];
            if (handleInfo.length > 1) {
                SECRECY_KEY = handleInfo[1];
            }
        }
        Map<Integer, List<BProviderFrameConfig>> handleTypeProviderFrameConfigMap = ServiceUtil.instance.getProviderFrameConfigService().getConfig(provider).stream()
                .sorted(Comparator.comparing(BProviderFrameConfig::getSort)).filter(e -> e.getHandleType() != null)
                .collect(Collectors.groupingBy(BProviderFrameConfig::getHandleType));
        dataLengthConfig = handleTypeProviderFrameConfigMap.get(HandleTypeEnum.DATA_LENGTH.getType()).get(0);
        satelliteConfig = handleTypeProviderFrameConfigMap.get(HandleTypeEnum.SATELLITE_MARK.getType()).get(0);
        infoTypeConfig = handleTypeProviderFrameConfigMap.get(HandleTypeEnum.INFORMATION_TYPE.getType()).get(0);
        sendSrcConfig = handleTypeProviderFrameConfigMap.get(HandleTypeEnum.SRC_MARK.getType()).get(0);
        sendTarConfig = handleTypeProviderFrameConfigMap.get(HandleTypeEnum.TAR_MARK.getType()).get(0);
        timeConfig = handleTypeProviderFrameConfigMap.get(HandleTypeEnum.TIME_LENGTH.getType()).get(0);
        dateConfig = handleTypeProviderFrameConfigMap.get(HandleTypeEnum.DATE_LENGTH.getType()).get(0);
        packageSeqConfig = handleTypeProviderFrameConfigMap.get(HandleTypeEnum.PACKAGE_SEQ.getType()).get(0);
        if (null != handleTypeProviderFrameConfigMap.get(HandleTypeEnum.VERSION.getType())) {
            versionConfig = handleTypeProviderFrameConfigMap.get(HandleTypeEnum.VERSION.getType()).get(0);
        }
        if (null != handleTypeProviderFrameConfigMap.get(HandleTypeEnum.RESERVE.getType())) {
            reserveConfig = handleTypeProviderFrameConfigMap.get(HandleTypeEnum.RESERVE.getType()).get(0);
        }
        // 检查是否有数传配置，并加载
        hexInfoTypeMap = JacksonUtil.jsonToMap(infoTypeConfig.getHandleDetail(), String.class, ProviderInfoType.class);
        hexInfoTypeMap.forEach((key, val) -> {
            infoTypeMap.put(val.getType(), key);
        });
        String dataTransKey = infoTypeMap.get(InformationTypeEnum.DATA_TRANS.getCode());
        if (StrUtil.isNotBlank(dataTransKey)) {
            dataTransConfig = hexInfoTypeMap.get(dataTransKey).getHandle().stream().filter(e -> e.getHandleType() != null)
                    .collect(Collectors.toMap(BProviderFrameConfig::getHandleType, e -> e));
        }
    }

    public void initSatelliteMap() {
        providerTcp.getTcpConfigs().forEach(tcpConfig -> {
            // 避免引用问题
            BSatellite satellite = ServiceUtil.instance.getSatelliteMap().get(tcpConfig.getSatelliteId()).copy();
            setCatalogNumber(satellite, tcpConfig.getSatelliteCode());
            providerTcp.getSatelliteMap().put(satellite.getCatalogNumber(), satellite);
            providerTcp.setLastSatellite(satellite);
        });
        log.info("{} 使用：{}", providerTcp.getTcpDesc(), providerTcp.getSatelliteMap().keySet());
    }

    /**
     * 生成遥测格式
     */
    public abstract InstructionData generateInstructionData(String sendData, BSatellite satellite);

    /**
     * 生成心跳格式
     */
    public abstract String generateHeartBeatData(BSatellite satellite);

    /**
     * 解析数据
     */
    public abstract NettyMessage parseHexDataMessage(String hexData);

    /**
     * 生成应答格式
     */
    public abstract String generateAckData(BSatellite satellite);

    public BProviderFrameConfig getSatelliteConfig() {
        return this.satelliteConfig;
    }


    protected Long getPackageSequence() {
        String redisKey = String.format(SatRedisGlobalConstant.STRING_SMC_INFORMATION_PROVIDER_PACKAGE_SEQUENCE,
                getProvider().getEnName());
        Long pckSeq = ServiceUtil.instance.getRedisService().incr(redisKey, 1);
        return CalculateUtil.circleAdd(pckSeq, 0, Long.valueOf(packageSeqConfig.getHandleDetail()));
    }

    protected String getTodaySumDateHex(LocalDateTime time, Integer length) {
        LocalDateTime satrt = LocalDateTimeUtil.parse(dateConfig.getHandleDetail(), "yyyy-MM-dd");
        Duration duration = Duration.between(satrt, time);
        return HexUtil.toFixedLengthHexString(duration.toDays() + 1, length);
    }

    /**
     * 当日零时开始累积的毫秒值，量化单位0.1ms
     *
     * @param time
     * @return
     */
    protected String getTodaySumMinutesHex(LocalDateTime time, Integer length) {
        LocalDateTime satrt = LocalDateTimeUtil.parse(LocalDateTimeUtil.format(time, "yyyy-MM-dd"), "yyyy-MM-dd");
        Duration duration = Duration.between(satrt, time);
        return HexUtil.toFixedLengthHexString(duration.toMillis() * 10, length);
    }

    /**
     * 高低位转换
     *
     * @param val
     * @return
     */
    protected String transBitValue(String val) {
        if (provider.getIsHighBit() && !isSourceData) {
            return HexUtil.reverseHex(val);
        }
        return val;
    }

    public abstract String generateTelemetryDemoData(String telemetryData, BSatellite satellite);

    public String getCatalogNumber(BSatellite satellite) {
        return satellite.getCatalogNumber();
    }

    public void setCatalogNumber(BSatellite satellite, String satelliteCode) {
        if (isSourceData) {
            satellite.setCatalogNumber(StrUtil.EMPTY);
        } else {
            satellite.setCatalogNumber(StrUtil.padPre(satelliteCode, getSatelliteConfig().getCodeLength(), '0'));
        }
    }


    public abstract void parseDataContent(String headData, NettyMessage msg, String hexData);

    public abstract String generateTransData(String frameData, BSatellite satellite);

    public abstract NettyMessage sourceDataTrans(byte[] sourceByte);


}
