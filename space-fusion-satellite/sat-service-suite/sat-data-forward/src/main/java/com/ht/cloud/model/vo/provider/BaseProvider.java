package com.ht.cloud.model.vo.provider;

import cn.hutool.core.date.LocalDateTimeUtil;
import com.ht.cloud.enums.InformationTypeEnum;
import com.ht.cloud.model.vo.ReceiveTcpConfig;
import com.ht.cloud.model.vo.TcpConfigDetail;
import com.ht.cloud.tcp.client.NettyMessage;
import com.ht.cloud.util.HexUtil;
import com.ht.cloud.util.TcpDataUtil;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Getter
@Slf4j
public abstract class BaseProvider {

    protected ReceiveTcpConfig receiveTcpConfig;

    protected Boolean isSourceData = false;

    protected String LOG_FMT = " %s = %s[%s] || ", SECRECY_KEY = null;

    /**
     * 来源信息映射卫星，做来源过滤
     */
    protected Map<String, TcpConfigDetail> satelliteMap;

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

    protected Map<Integer, BProviderFrameConfig> dataTrasnConfig = new HashMap<>();   // 数传配置

    public void loadProviderConfig(ReceiveTcpConfig receiveTcpConfig) {

        this.receiveTcpConfig = receiveTcpConfig;

        satelliteConfig = BProviderFrameConfig.builder().name("卫星标识").codeOffset(0).codeLength(6).handleDetail("000000").build();
        sendSrcConfig = BProviderFrameConfig.builder().name("信源地址").codeOffset(satelliteConfig.getCodeOffset() + satelliteConfig.getCodeLength()).codeLength(8).build();
        sendTarConfig = BProviderFrameConfig.builder().name("目标地址").codeOffset(sendSrcConfig.getCodeOffset() + sendSrcConfig.getCodeLength()).codeLength(8).build();
        infoTypeConfig = BProviderFrameConfig.builder().name("信息类别").codeOffset(sendTarConfig.getCodeOffset() + sendTarConfig.getCodeLength()).codeLength(8).build();
        packageSeqConfig = BProviderFrameConfig.builder().name("包序号").codeOffset(infoTypeConfig.getCodeOffset() + infoTypeConfig.getCodeLength()).codeLength(8).build();
        dateConfig = BProviderFrameConfig.builder().name("日期").codeOffset(packageSeqConfig.getCodeOffset() + packageSeqConfig.getCodeLength()).codeLength(4).handleDetail("2000-01-01").build();
        timeConfig = BProviderFrameConfig.builder().name("时间").codeOffset(dateConfig.getCodeOffset() + dateConfig.getCodeLength()).codeLength(8).build();
        dataLengthConfig = BProviderFrameConfig.builder().name("数据域长度").codeOffset(timeConfig.getCodeOffset() + timeConfig.getCodeLength()).codeLength(4).build();

        log.info("长度共 {} 字节", (dataLengthConfig.getCodeOffset() + dataLengthConfig.getCodeLength()) / 2);

        // 检查是否有数传配置，并加载
        ProviderInfoType providerInfoType = new ProviderInfoType(InformationTypeEnum.TELEMETRY.getCode());
        providerInfoType.getHandle().add(BProviderFrameConfig.builder().name("状态码").codeOffset(0).codeLength(2).build());
        providerInfoType.getHandle().add(BProviderFrameConfig.builder().name("时标").codeOffset(2).codeLength(8).build());
        providerInfoType.getHandle().add(BProviderFrameConfig.builder().name("遥测帧信息").codeOffset(10).codeLength(-1).build());
        hexInfoTypeMap.put("00100603", providerInfoType);
        hexInfoTypeMap.put("00060001", new ProviderInfoType(InformationTypeEnum.HEARTBEAT.getCode()));
        hexInfoTypeMap.forEach((key, val) -> {
            infoTypeMap.put(val.getType(), key);
        });

    }

    public void initSatelliteMapMap() {
        this.satelliteMap = new HashMap<>();
        receiveTcpConfig.getDetailList().forEach(item -> {
            satelliteMap.put(item.getSatCode(), item);
        });
        log.info("{} 使用：{}", receiveTcpConfig.getClientInfo(), satelliteMap.keySet());
    }


    /**
     * 生成心跳格式
     */
    public abstract String generateHeartBeatData(TcpConfigDetail configDetail);


    /**
     * 解析数据
     */
    public abstract NettyMessage parseHexDataMessage(String hexData);


    public BProviderFrameConfig getSatelliteConfig() {
        return this.satelliteConfig;
    }


    protected Long getPackageSequence() {
        return TcpDataUtil.dfhPackageAtomic.incrementAndGet();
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
        if (receiveTcpConfig.isHexBit()) {
            return val;
        }
        return HexUtil.reverseHex(val);
    }

    public String getCatalogNumber(TcpConfigDetail configDetail) {
        return configDetail.getCatalogNumber();
    }

    public abstract void parseDataContent(String headData, NettyMessage msg, String hexData);

}
