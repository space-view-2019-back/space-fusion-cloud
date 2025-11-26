package com.ht.cloud.telemetry.frame;

import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.model.bo.HealthCheckMessageBO;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.DelayFlagEnum;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import com.ht.cloud.model.vo.FrameUnpackResult;
import com.ht.cloud.model.vo.TelemetryParseConfig;
import com.ht.cloud.telemetry.param.ProtocolParam;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.sql.Timestamp;
import java.util.List;

/**
 * @program: sat-manager-cloud
 * @description: 遥测帧对象公共父类
 * @author: JiachengLai
 * @create: 2021-01-07
 **/
@Data
@Slf4j
public abstract class BaseTelemetryFrame {

    /**
     * 遥测帧数据
     */
    protected byte[] data;

    /**
     * 遥测帧所属卫星id
     */
    protected Long satelliteId;

    /**
     * 遥测帧所属卫星
     */
    protected BSatellite satellite;

    /**
     * 遥测帧所属卫星中文名
     */
    protected String satelliteCnName;

    /**
     * 遥测帧解析配置
     */
    protected TelemetryParseConfig parseConfig;

    /**
     * 遗留给下一帧的数据域
     */
    protected byte[] leftData;

    /**
     * 帧计数
     */
    protected Integer frameCount;

    /**
     * 星上时间
     */
    protected Timestamp satelliteTime;

    /**
     * 插入时间
     */
    protected Timestamp insertTime;

    /**
     * 遥测帧所属任务id
     */
    protected Long taskId;

    /**
     * 遥测帧延遥标识
     */
    protected DelayFlagEnum delayFlag;

    /**
     * 遥测帧是否正确
     */
    protected Boolean valid = true;

    /**
     * 遥测帧解包
     */
    public abstract FrameUnpackResult unpack() throws Exception;

    /**
     * 解析遥测包
     */
    public abstract List<BPackageData> unpackPackages();

    public BaseTelemetryFrame(BSatellite satellite, TelemetryParseConfig parseConfig, byte[] frameData) {
        this.satelliteId = satellite.getId();
        this.delayFlag = DelayFlagEnum.ALL;

        /* 设置遥测帧解析配置 */
        this.parseConfig = parseConfig;
        if (parseConfig.getFrameInsertTime() == null) {
            this.parseConfig.setFrameInsertTime(new Timestamp(System.currentTimeMillis()));
        }
        this.insertTime = parseConfig.getFrameInsertTime();
        this.taskId = parseConfig.getTelemetryPlanId();

        /* 获取当前星详情与解析规则 */
        this.satellite = satellite;
        this.satelliteCnName = satellite.getCnName();

        /* 设置帧数据 */
        this.data = frameData;
    }

    /**
     * 校验遥测帧是否重复
     * true-重复 false-不重复
     *
     * @param satelliteId 卫星ID
     * @param frame       遥测帧内容
     */
    public static Boolean isDuplicated(Long satelliteId, byte[] frame) {
        if (CacheManager.isFrameExist(satelliteId, frame)) {
            return true;
        }
        CacheManager.recordFrame(satelliteId, frame);
        return false;
    }


    /**
     * 创建BFrameData
     */
    public BFrameData makeBFrameData() {
        return new BFrameData(
                this.satelliteId,
                this.data, this.frameCount, this.valid,
                this.satelliteTime, this.insertTime,
                this.taskId, this.parseConfig.getCanFlag() ? TelemetryTypeEnum.CAN_MIXED : TelemetryTypeEnum.MIXED);
    }

    /**
     * 创建HealthCheckMessageBO
     */
    public HealthCheckMessageBO makeHealthCheckMessageBO(FrameUnpackResult unpackResult) {
        HealthCheckMessageBO frameMsg = new HealthCheckMessageBO();
        frameMsg.setSatelliteId(this.satelliteId);
        frameMsg.setPackageDataList(unpackResult.getPackageDataList());
        frameMsg.setSatelliteTime(this.satelliteTime);
        frameMsg.setFrameInsertTime(this.insertTime);
        frameMsg.setFrameData(unpackResult.getFrameData());
        frameMsg.setParseConfig(this.parseConfig);
        return frameMsg;
    }

    public BParamData getFixedData(String paramCode, byte[] data) {
        BParam param = CacheManager.getBParam(satelliteId, paramCode);
        ProtocolParam protocolParam = CacheManager.getParamIdProtocolParamCache(param.getId());
        try {
            return protocolParam.unpack(null, delayFlag, data, null, null, Boolean.FALSE);
        } catch (Exception e) {
            log.error("卫星[{}]参数[{}]提取异常！", param.getSatelliteId(), param.getParaCode());
            e.printStackTrace();
            return null;
        }
    }
}
