package com.ht.cloud.model.entity;

import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonValue;
import com.ht.cloud.model.bo.satellite.OrbitControlConfig;
import com.ht.cloud.model.bo.satellite.SatelliteExpInfo;
import com.ht.cloud.utils.ByteUtil;
import com.sf.core.handlers.JacksonTypeHandler;
import com.sf.core.utils.HexUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import lombok.*;

import java.io.Serializable;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * <p>
 *
 * </p>
 *
 * @author JiachengLai
 * @since 2021-04-01
 */
@Data
@NoArgsConstructor
@TableName(autoResultMap = true)
public class BSatellite implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-int8雪花算法
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 卫星名称（中文）
     */
    private String cnName;

    /**
     * 卫星名称（英文）
     */
    private String enName;

    /**
     * 美国航天部队分配给卫星的目录号
     */
    private String catalogNumber;

    /**
     * 地面站分配给卫星的目录号
     */
    private String stationCatalogNumber;

    /**
     * 在Cesium上显示的名称
     */
    private String labelName;

    /**
     * 是否启用(t-启动 f-禁用)
     */
    private Boolean status;

    /**
     * 发射时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime launchTime;

    /**
     * 卫星头像
     */
    private String avatar;

    /**
     * 额外信息
     */
    private String expInfo;

    /**
     * 退役时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime retireTime;


    /**
     * 卫星寿命
     */
    private LocalDateTime lifeTime;

    /**
     * 载荷开机时间,单位:秒
     */
    private Long payloadBootTimeLimit;

    /**
     * 数传开机时间,单位:秒
     */
    private Long dataTransmitBootTimeLimit;

    /**
     * 载荷与数传间隔时间,单位:秒
     */
    private Long payloadTransmitIntervalLimit;

    /**
     * 延时星时偏移最大范围（秒）,负数关闭，对S7，8有效
     */
    private Long realTimeOffsetRange;

    /**
     * 卫星所属星座ID,对应b_constellation表
     */
    private Long constellationId;

    /**
     * 卫星别名（主要用于前端展示使用）
     */
    private String alias;

    /**
     * 轨道倾角
     */
    private String orbitDip;

    /**
     * 轨道高度
     */
    private String orbitHeight;

    /**
     * 健康描述
     */
    private String healthDesc;

    /**
     * 卫星识别码
     */
    private String signCode;

    /**
     * 指令虚拟信道识别字
     */
    private String instructionVirtualChannel;

    /**
     * 指令地址同步字
     */
    private String instructionSatelliteCode;

    /**
     * 指令异或字
     */
    private String instructionXorKey;

    /**
     * 指令方式字
     */
    private String instructionMethodCodeMap;

    /**
     * 文件数据处理配置
     */
    private String handleDataConfig;

    /**
     * 码速率配置
     */
    private String codeRateConfig;

    /**
     * 基准时间（UTC）
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime baseTime;

    /**
     * 与地面站的轨道周期计数偏差
     */
    private Integer periodNumOffset;


    /**
     * 系统配置
     */
    private String systemConfig;

    /**
     * 是否故障
     */
    private boolean error;

    /**
     * 实时数传件通知地址
     */
    private String datNotifyUrl;

    /**
     * 数传文件解析配置
     */
    private String dataTransmissionParseConfig;

    /**
     * 遥测帧解析配置（此字段必须放在frameType之前，否则调用frameType的setter时此字段为null）
     */
    private String frameParseConfig;

    /**
     * 遥测帧类型，1-普通帧 2-微厘帧
     */
    private FrameTypeEnum frameType;

    /**
     * 排序 越小越在前
     */
    private Integer sort;

    /**
     * 主任设计师
     */
    private String chiefDesigner;

    /**
     * 运管负责人
     */
    private Long operationsManager;

    /**
     * 卫星成像视场配置（Field of View, FOV）
     */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private FovConfig fovConfig;

    private String aisConfig;

    /**
     *   微厘数推送渠道 (01:S频道, 06:X频道，如果为空，推送全部)
     */
    private String pushChannel;

    /**
     *  是否在轨管理(t-是 f-否)
     */
    private Boolean manage;

    /**
     * 最近一条轨道参数的ID
     */
    private Long lastMeanOrbitId;

    /*====================自定义参数=========================*/

    /**
     * 卫星所属星座
     */
    @TableField(exist = false)
    private String constellation;

    /**
     * 卫星详情信息
     */
    @TableField(exist = false)
    private List<BSatellite> bSatelliteDetails;

    /**
     * 卫星参数列表
     */
    @TableField(exist = false)
    private List<BParam> paramList;

    /**
     * 卫星对应的参数
     */
    @TableField(exist = false)
    private String paramName;

    /**
     * 卫星运行时间
     */
    @TableField(exist = false)
    private String runTime;

    /**
     * 站点数目
     */
    @TableField(exist = false)
    private Long stationCount = 0L;

    /**
     * 机器人数目
     */
    @TableField(exist = false)
    private Long robotCount = 0L;

    /**
     * 卫星关联的地面站list
     */
    @TableField(exist = false)
    private List<Long> stationIdList;

    /**
     * 卫星配备的钉钉机器人list
     */
    @TableField(exist = false)
    private List<BDingTalkRobot> robotList;

    /**
     * 是否订阅该卫星参数报警
     */
    @TableField(exist = false)
    private Boolean isParamErrorAlarm;

    /**
     * 是否订阅该卫星出入境提醒
     */
    @TableField(exist = false)
    private Boolean isSatelliteInfoReminder;

    /**
     * 是否输出辅助文件
     */
    @TableField(exist = false)
    private Boolean outAssistData = false;

    /**
     * 卫星关联的机器人列表
     */
    @TableField(exist = false)
    private List<Long> robotIds;

    @TableField(exist = false)
    private RegularFrameParseConfig regularFrameParseConfig;

    @TableField(exist = false)
    private ALNESFrameParseConfig alnesFrameParseConfig;

    /**
     * 轨控信息
     */
    @TableField(exist = false)
    private OrbitControlConfig orbitControlConfig;

    public SatelliteExpInfo transExpInf() {
        SatelliteExpInfo satelliteExpInfo = JacksonUtil.parseObject(getExpInfo(), SatelliteExpInfo.class);
        orbitControlConfig = satelliteExpInfo.getOrbitControl();
        setExpInfo("");
        return satelliteExpInfo;
    }

    public BSatellite(String cnName, Long id, String frameParseConfig) {
        this.cnName = cnName;
        this.id = id;
        this.frameParseConfig = frameParseConfig;
    }

    public static void main(String[] args) {
        AesParseConfig aesParseConfig = new AesParseConfig();
        aesParseConfig.setLockParamInfoA("YY0011#01");
        aesParseConfig.setTelemetryEncryptInfoA("YY0026#01");
        aesParseConfig.setInstructionEncryptInfoA("YY0027#01");
        aesParseConfig.setEncryptSeqParamA("YY0028");

        aesParseConfig.setLockParamInfoB("YY0039#01");
        aesParseConfig.setTelemetryEncryptInfoB("YY0054#01");
        aesParseConfig.setInstructionEncryptInfoB("YY0055#01");
        aesParseConfig.setEncryptSeqParamB("YY0056");
        System.out.println(JacksonUtil.toJsonString(aesParseConfig));
    }

    public String getPlanCode(LocalDateTime time) {
        return enName + "_" + LocalDateTimeUtil.format(time, "yyMMddHHmm");
    }

    public BSatellite copy() {
        BSatellite copy = new BSatellite(cnName, id, frameParseConfig);
        copy.setFrameType(frameType);
        copy.setEnName(enName);
        return copy;
    }


    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null) {
            return false;
        }
        if (getClass() != obj.getClass()) {
            return false;
        }
        BSatellite other = (BSatellite) obj;
        if (id == null) {
            return other.id == null;
        } else {
            return id.equals(other.id);
        }
    }

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + ((id == null) ? 0 : id.hashCode());
        return result;
    }

    @Getter
    @AllArgsConstructor
    public enum FrameTypeEnum {
        NULL(null),
        REGULAR(1),
        ALNES(2);

        @Setter
        @EnumValue
        private Integer type;

        @JsonCreator
        public static FrameTypeEnum getEnumByType(Integer type) {
            if (type == null) {
                return NULL;
            }
            FrameTypeEnum[] enums = FrameTypeEnum.values();
            for (FrameTypeEnum temp : enums) {
                if (type.equals(temp.type)) {
                    return temp;
                }
            }
            return NULL;
        }

        @JsonValue
        public Integer getType() {
            return type;
        }
    }

    public void setFrameType(FrameTypeEnum frameType) {
        this.frameType = frameType;
        if (frameType != null) {
            switch (frameType) {
                case REGULAR:
                    this.regularFrameParseConfig = JacksonUtil.parseObject(this.frameParseConfig, RegularFrameParseConfig.class);
                    if (ObjectUtil.isNotNull(regularFrameParseConfig.getAesParseConfig())) {
                        regularFrameParseConfig.resetAesDataConfig();
                        regularFrameParseConfig.getAesParseConfig().initCfg();
                    }
                    break;
                case ALNES:
                    this.alnesFrameParseConfig = JacksonUtil.parseObject(this.frameParseConfig, ALNESFrameParseConfig.class);
                    break;
            }
        }
    }

    /**
     * 常规遥测帧解析配置
     */
    @Data
    public static class RegularFrameParseConfig {
        /**
         * 遥测帧正则
         */
        private String frameRegex;

        /**
         * 计算差错控制域时使用的数据类型
         * 使用加扰/解扰数据计算差错控制域
         */
        private String checkSumDataType;

        /**
         * 单字节累加和
         */
        private boolean calcSignByte = false;

        /**
         * 固定包标识
         */
        private String fixedPkgCode = "30";

        /**
         * 星时基准时间（UTC+8）
         */
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
        private Timestamp satelliteTimeBaseTime;

        /* =========以下内容为自动生成========= */
        /**
         * 帧字节帧长
         */
        private Integer frameByteLen;

        /**
         * 帧头
         */
        private byte[] frameHeader;

        /**
         * 帧同步码
         */
        private byte[] identifier;

        /**
         * 遥测帧匹配标识（帧头+帧同步码）
         */
        private byte[] frameMatchIdentifier;

        /**
         * 固定遥测区——字节起始位置
         */
        private Integer fixedPackageDataByteStart;

        /**
         * 固定遥测区——字节长度
         */
        private Integer fixedPackageDataByteLen;

        /**
         * 帧计数——字节起始位置
         */
        private Integer frameCountByteStart;

        /**
         * 帧计数——字节长度
         */
        private Integer frameCountByteLen;

        /**
         * 首包头指针——字节起始位置
         */
        private Integer firstPackageHeaderPointerByteStart;

        /**
         * 首包头指针——字节长度
         */
        private Integer firstPackageHeaderPointerByteLen;

        /**
         * 帧数据域——字节起始位置
         */
        private Integer dataByteStart;

        /**
         * 帧数据域——字节长度
         */
        private Integer dataByteLen;

        /**
         * 差错控制域——字节起始位置
         */
        private Integer checksumByteStart;

        /**
         * 差错控制域——字节长度
         */
        private Integer checksumByteLen;

        private AesParseConfig aesParseConfig;

        /**
         * 在设置frameRegex时，补全自动生成字段
         */
        public void setFrameRegex(String frameRegex) {
            this.frameRegex = frameRegex;
            if (StrUtil.isEmpty(frameRegex)) {
                return;
            }

            final String regex = "[A-Za-z0-9]+";
            Pattern pattern = Pattern.compile(regex);
            Matcher matcher = pattern.matcher(frameRegex);
            int byteIndex = 0;
            // 设置帧同步头
            matcher.find();
            this.frameHeader = HexUtil.hexToBytes(matcher.group(0));
            // 设置卫星识别码
            matcher.find();
            this.identifier = HexUtil.hexToBytes(matcher.group(0));
            // 设置遥测帧匹配标识
            this.frameMatchIdentifier = ByteUtil.concat(this.frameHeader, this.identifier);
            byteIndex += this.frameMatchIdentifier.length;
            // 设置固定遥测区信息
            matcher.find();
            this.fixedPackageDataByteStart = byteIndex;
            this.fixedPackageDataByteLen = Integer.parseInt(matcher.group(0)) >> 1;
            byteIndex += this.fixedPackageDataByteLen;
            // 设置帧计数信息
            matcher.find();
            this.frameCountByteStart = byteIndex;
            this.frameCountByteLen = Integer.parseInt(matcher.group(0)) >> 1;
            byteIndex += this.frameCountByteLen;
            // 设置首包头指针信息
            matcher.find();
            this.firstPackageHeaderPointerByteStart = byteIndex;
            this.firstPackageHeaderPointerByteLen = Integer.parseInt(matcher.group(0)) >> 1;
            byteIndex += this.firstPackageHeaderPointerByteLen;
            // 设置帧数据域信息
            matcher.find();
            this.dataByteStart = byteIndex;
            this.dataByteLen = Integer.parseInt(matcher.group(0)) >> 1;
            byteIndex += this.dataByteLen;
            // 设置差错控制域信息
            matcher.find();
            this.checksumByteStart = byteIndex;
            this.checksumByteLen = Integer.parseInt(matcher.group(0)) >> 1;
            byteIndex += this.checksumByteLen;
            // 设置帧字节长度
            this.frameByteLen = byteIndex;
        }

        public void resetAesDataConfig() {
            // AES加密数据域为：帧数据域+差错控制域
            checksumByteStart = dataByteLen;
            dataByteLen = dataByteLen + checksumByteLen;
        }
    }

    /**
     * AES加密配置
     */
    @Data
    public static class AesParseConfig {
        /**
         * 测控机下行配置(A)
         */
        private String lockParamInfoA;

        /**
         * 遥控明密状态(A)
         */
        private String telemetryEncryptInfoA;

        /**
         * 遥测明密状态(A)
         */
        private String instructionEncryptInfoA;

        /**
         * 活动密钥索引(A)
         */
        private String encryptSeqParamA;

        /**
         * 测控机下行配置(B)
         */
        private String lockParamInfoB;

        /**
         * 遥控明密状态(B)
         */
        private String telemetryEncryptInfoB;

        /**
         * 遥测明密状态(B)
         */
        private String instructionEncryptInfoB;

        /**
         * 活动密钥索引(B)
         */
        private String encryptSeqParamB;

        /*=======实体转换=====*/

        /**
         * 测控机下行配置(A)(备用)
         */
        private AesParamParseConfig lockParamCfgA;

        /**
         * 遥控明密状态(A)
         */
        private AesParamParseConfig telemetryEncryptCfgA;

        /**
         * 遥测明密状态(A)
         */
        private AesParamParseConfig instructionEncryptCfgA;


        /**
         * 测控机下行配置(B)
         */
        private AesParamParseConfig lockParamCfgB;

        /**
         * 遥控明密状态(B)
         */
        private AesParamParseConfig telemetryEncryptCfgB;

        /**
         * 遥测明密状态(B)
         */
        private AesParamParseConfig instructionEncryptCfgB;

        public void initCfg() {
            this.lockParamCfgA = AesParamParseConfig.transEty(lockParamInfoA);
            this.telemetryEncryptCfgA = AesParamParseConfig.transEty(telemetryEncryptInfoA);
            this.instructionEncryptCfgA = AesParamParseConfig.transEty(instructionEncryptInfoA);

            this.lockParamCfgB = AesParamParseConfig.transEty(lockParamInfoB);
            this.telemetryEncryptCfgB = AesParamParseConfig.transEty(telemetryEncryptInfoB);
            this.instructionEncryptCfgB = AesParamParseConfig.transEty(instructionEncryptInfoB);
        }

    }

    /**
     * 常规遥测帧解析配置
     */
    @Data
    public static class ALNESFrameParseConfig {
        /**
         * 信息时间(bin)正则
         */
        private String satelliteInfoBinRegex;

        /**
         * 星时基准时间（UTC+8）
         */
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
        private LocalDateTime satelliteTimeBaseTime;

        /**
         * 图像参数
         */
        private String imageParam;

        /**
         * 图像包标记
         */
        private String imagePackageFlag;
    }

    @Data
    public static class FovConfig {
        /**
         * 视场传感器类型
         */
        private SensorTypeEnum sensorType;

        /**
         * 最大侧摆角，单位：角度
         */
        private Double maxYawAngle;

        /* =================矩形视场================= */
        /**
         * 垂直半视场角（Vertical Half Field of View）
         * 设备（如相机或传感器）的中心线向上（或向下）到视场边缘的最大角度。它是垂直视场角度的一半，用于描述设备在垂直方向上能够覆盖的一半视场范围。
         * 单位：角度
         */
        private Double verticalHalfAngle;

        /**
         * 水平半视场角（Horizontal Half Field of View）
         * 设备的中心线向左（或向右）到视场边缘的最大角度。它是水平视场角度的一半，用于描述设备在水平方向上能够覆盖的一半视场范围。
         * 单位：角度
         */
        private Double horizontalHalfAngle;

        @AllArgsConstructor
        public enum SensorTypeEnum {
            RECTANGULAR("RECTANGULAR"), // 矩形
            CIRCLE("CIRCLE"); // 圆形

            @Setter
            @EnumValue
            private String type;

            @JsonCreator
            public static SensorTypeEnum getEnumByType(String type) {
                SensorTypeEnum[] enums = SensorTypeEnum.values();
                for (SensorTypeEnum temp : enums) {
                    if (temp.type.equals(type)) {
                        return temp;
                    }
                }
                return null;
            }

            @JsonValue
            public String getType() {
                return type;
            }
        }
    }

    /**
     * AES参数加密配置
     */
    @Data
    public static class AesParamParseConfig {

        /**
         * 参数代号
         */
        private String pramCode;

        /**
         * 正确值(源码)
         */
        private String value;

        public static AesParamParseConfig transEty(String cfgInfo) {
            AesParamParseConfig aesParamParseConfig = new AesParamParseConfig();
            String[] cfgInfos = cfgInfo.split("#");
            aesParamParseConfig.setPramCode(cfgInfos[0]);
            aesParamParseConfig.setValue(cfgInfos[1]);
            return aesParamParseConfig;
        }
    }

    public static SatelliteExpInfo transExp(String expInfo) {
        if (StrUtil.isNotEmpty(expInfo)) {
            return JacksonUtil.parseObject(expInfo, SatelliteExpInfo.class);
        }
        return null;
    }
}
