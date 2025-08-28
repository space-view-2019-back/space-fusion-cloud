package com.ht.cloud.model.bo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.entity.BFrameData;
import com.ht.cloud.model.entity.BPackageData;
import com.ht.cloud.model.vo.TelemetryParseConfig;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.sql.Timestamp;
import java.util.List;

/**
 * @program: sat-manager-cloud
 * @description: 遥测数据MQ信息对象体
 * @author: JiachengLai
 * @create: 2022-01-27
 **/

@Data
@AllArgsConstructor
@NoArgsConstructor
public class HealthCheckMessageBO {
    /**
     * 卫星id
     */
    private Long satelliteId;

    /**
     * 遥测帧数据（传递用于遥测帧星时校准后入库）
     */
    private BFrameData frameData;

    /**
     * 遥测包数据，内部包含paramDataList
     */
    private List<BPackageData> packageDataList;

    /**
     * 遥测帧实遥星时
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss.SSS")
    private Timestamp satelliteTime;

    /**
     * 遥测帧插入时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss.SSS")
    private Timestamp frameInsertTime;

    /**
     * 遥测解析配置
     */
    private TelemetryParseConfig parseConfig;

}
