package com.ht.cloud.telemetry.pkg;

import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.enums.DelayFlagEnum;
import com.ht.cloud.model.vo.TelemetryParseConfig;
import lombok.Data;

import java.sql.Timestamp;

/**
 * @program: sat_manager
 * @description:
 * @author: JiachengLai
 * @create: 2021-01-08
 **/

@Data
public abstract class BaseTelemetryPackage {

    /**
     * 解析配置
     */
    protected TelemetryParseConfig parseConfig;

    /**
     * 所属卫星
     */
    protected BSatellite satellite;

    /**
     * 当前包对应星上时间
     */
    protected Timestamp satelliteTime;

    /**
     * 当前包对应插入时间
     */
    protected Timestamp insertTime;

    /**
     * 任务id
     */
    protected Long taskId;

    /**
     * 是否解析包中遥测参数
     */
    protected Boolean unpackParam;

    /**
     * 包数据域
     */
    protected byte[] data;

    /**
     * 延遥标志
     */
    protected DelayFlagEnum delayFlag;

    /**
     * CAN数据标志
     */
    protected Boolean canFlag;

    /**
     * 遥测包正确性标志
     */
    protected Boolean valid;

}
