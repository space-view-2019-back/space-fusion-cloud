package com.ht.cloud.model.vo;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.dslplatform.json.CompiledJson;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.*;

import java.sql.Timestamp;

/**
 * @program: sat-manager-cloud-automatic-service
 * @description: 遥测解析配置
 * @author: JiachengLai
 * @create: 2022-08-25
 **/

@Builder
@CompiledJson
public class TelemetryParseConfig {

    /**
     * 测控圈次id
     */
    private Long telemetryPlanId;

    /**
     * 遥测帧接收时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss.SSS")
    public Timestamp frameInsertTime;

    /**
     * 数据类型
     */
    public DataTypeEnum dataTypeEnum;
    /* ++++++++++++++++++++++++++遥测解析配置++++++++++++++++++++++++++ */

    /**
     * 是否CAN数据,true-can数据 false-实时数据
     */
    @Builder.Default
    private boolean canFlag = false;

    /**
     * 是否跳过延时遥测解析（一般用于CAN遥测帧解析）
     */
    private boolean skipDelayedPackage = false;

    /**
     * 是否解析参数
     */
    private boolean parseParam = true;

    /**
     * 是否需要解扰数据
     */
    private boolean decryptData = false;

    /**
     * 是否为临时解析
     */
    private boolean tempParse = false;

    /**
     * 是否解析自定义参数
     */
    private boolean parseCustomizedParam;

    /* ++++++++++++++++++++++++++健康判读解析配置++++++++++++++++++++++++++ */
    /**
     * 是否发送至健康判读
     */
    @Builder.Default
    private boolean sendToHealthCheckQueue = true;

    /**
     * 是否入库
     */
    @Builder.Default
    private boolean saveToDB = true;

    /**
     * 是否WebSocket推送
     */
    private boolean pushByWebsocket;

    public TelemetryParseConfig(Long taskId, Timestamp frameInsertTime, DataTypeEnum dataTypeEnum, Boolean canFlag) {
        this(dataTypeEnum);
        this.telemetryPlanId = taskId;
        this.frameInsertTime = frameInsertTime;
        this.dataTypeEnum = dataTypeEnum;
        this.canFlag = canFlag;

    }


    public TelemetryParseConfig(Long telemetryPlanId, Timestamp frameInsertTime, DataTypeEnum dataTypeEnum, boolean canFlag, boolean skipDelayedPackage, boolean parseParam, boolean decryptData, boolean tempParse, boolean parseCustomizedParam, boolean sendToHealthCheckQueue, boolean saveToDB, boolean pushByWebsocket) {
        this.telemetryPlanId = telemetryPlanId;
        this.frameInsertTime = frameInsertTime;
        this.dataTypeEnum = dataTypeEnum;
        this.canFlag = canFlag;
        this.skipDelayedPackage = skipDelayedPackage;
        this.parseParam = parseParam;
        this.decryptData = decryptData;
        this.tempParse = tempParse;
        this.parseCustomizedParam = parseCustomizedParam;
        this.sendToHealthCheckQueue = sendToHealthCheckQueue;
        this.saveToDB = saveToDB;
        this.pushByWebsocket = pushByWebsocket;
    }

    public TelemetryParseConfig(DataTypeEnum dataTypeEnum) {
        switch (dataTypeEnum) {
            case REALTIME -> {
                this.sendToHealthCheckQueue = true;
                this.skipDelayedPackage = false;
                this.parseParam = true;
                this.parseCustomizedParam = true;
                this.pushByWebsocket = true;
            }
            case CAN -> {
                this.sendToHealthCheckQueue = true;
                this.skipDelayedPackage = true;
                this.parseParam = true;
                this.parseCustomizedParam = false;
                this.pushByWebsocket = false;
            }
            case PLAYBACK -> {
                this.sendToHealthCheckQueue = true;
                this.skipDelayedPackage = false;
                this.parseParam = true;
                this.parseCustomizedParam = true;
                this.pushByWebsocket = true;
            }
            case ONLY_UNPACK_PACKAGE -> {
                this.sendToHealthCheckQueue = false;
                this.skipDelayedPackage = false;
                this.parseParam = false;
                this.parseCustomizedParam = false;
                this.pushByWebsocket = false;
                this.tempParse = true;
                this.decryptData = true;
            }
            case NO_SEND_HEALTH_MONITOR -> {
                this.sendToHealthCheckQueue = false;
                this.skipDelayedPackage = false;
                this.parseParam = true;
                this.parseCustomizedParam = true;
                this.pushByWebsocket = false;
            }
        }
    }

    @Getter
    @AllArgsConstructor
    public enum DataTypeEnum {
        REALTIME(1, "实时遥测"),
        CAN(2, "CAN数据"),
        PLAYBACK(3, "回放数据"),
        ONLY_UNPACK_PACKAGE(4, "仅解包不解参不判读"),
        NO_SEND_HEALTH_MONITOR(5, "不发送至健康判读微服务");

        @JsonValue
        @EnumValue
        private final Integer type;

        private final String desc;

        @JsonCreator
        public static DataTypeEnum getEnumByType(Integer type) {
            DataTypeEnum[] enums = DataTypeEnum.values();
            for (DataTypeEnum temp : enums) {
                if (temp.type.equals(type)) {
                    return temp;
                }
            }
            return null;
        }
    }


    public TelemetryParseConfig() {
    }

    public Long getTelemetryPlanId() {
        return telemetryPlanId;
    }

    public void setTelemetryPlanId(Long telemetryPlanId) {
        this.telemetryPlanId = telemetryPlanId;
    }

    public Timestamp getFrameInsertTime() {
        return frameInsertTime;
    }

    public void setFrameInsertTime(Timestamp frameInsertTime) {
        this.frameInsertTime = frameInsertTime;
    }

    public DataTypeEnum getDataTypeEnum() {
        return dataTypeEnum;
    }

    public void setDataTypeEnum(DataTypeEnum dataTypeEnum) {
        this.dataTypeEnum = dataTypeEnum;
    }

    public boolean isCanFlag() {
        return canFlag;
    }

    public void setCanFlag(boolean canFlag) {
        this.canFlag = canFlag;
    }

    public boolean isSkipDelayedPackage() {
        return skipDelayedPackage;
    }

    public void setSkipDelayedPackage(boolean skipDelayedPackage) {
        this.skipDelayedPackage = skipDelayedPackage;
    }

    public boolean isParseParam() {
        return parseParam;
    }

    public void setParseParam(boolean parseParam) {
        this.parseParam = parseParam;
    }

    public boolean isDecryptData() {
        return decryptData;
    }

    public void setDecryptData(boolean decryptData) {
        this.decryptData = decryptData;
    }

    public boolean isTempParse() {
        return tempParse;
    }

    public void setTempParse(boolean tempParse) {
        this.tempParse = tempParse;
    }

    public boolean isParseCustomizedParam() {
        return parseCustomizedParam;
    }

    public void setParseCustomizedParam(boolean parseCustomizedParam) {
        this.parseCustomizedParam = parseCustomizedParam;
    }

    public boolean isSendToHealthCheckQueue() {
        return sendToHealthCheckQueue;
    }

    public void setSendToHealthCheckQueue(boolean sendToHealthCheckQueue) {
        this.sendToHealthCheckQueue = sendToHealthCheckQueue;
    }

    public boolean isSaveToDB() {
        return saveToDB;
    }

    public void setSaveToDB(boolean saveToDB) {
        this.saveToDB = saveToDB;
    }

    public boolean isPushByWebsocket() {
        return pushByWebsocket;
    }

    public void setPushByWebsocket(boolean pushByWebsocket) {
        this.pushByWebsocket = pushByWebsocket;
    }
}
