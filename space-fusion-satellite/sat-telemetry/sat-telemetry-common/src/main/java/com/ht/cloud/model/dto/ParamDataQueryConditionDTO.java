package com.ht.cloud.model.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import com.ht.cloud.model.enums.TimeTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * @program: sat-manager-cloud
 * @description: 遥测参数查询条件类
 * @author: JiachengLai
 * @create: 2023-07-01
 **/

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ParamDataQueryConditionDTO extends QuerySatelliteDTO {


    /**
     * 参数ID数组
     */
    private Long[] paramIds;

    /**
     * 参数类型 1-全部类型 2-实时遥测参数 3-延时遥测参数
     */
    private TelemetryTypeEnum[] paramTypes;

    /**
     * 查询时间类型 0-星上时间 1-插入时间
     */
    private TimeTypeEnum timeType;

    /**
     * 查询时间范围
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime[] searchTimeRange;

    /**
     * 是否关联指令查询（queryForTable接口用）
     */
    private boolean showInstructionInfo;

    /**
     * 是否显示源码值（exportToExcel接口用）
     */
    private boolean showRawValue;

    /**
     * 是否显示工程值（不带单位）（exportToExcel接口用）
     */
    private boolean showParamValue;

    /**
     * 是否显示工程值（带单位）（exportToExcel接口用）
     */
    private boolean showParamValueDetail;

    /**
     * 是否显示插入时间（exportToExcel接口用）
     */
    private boolean showInsertTime;

    /**
     * 是否显示星上时间（exportToExcel接口用）
     */
    private boolean showSatelliteTime;

    /**
     * 是否显示精确的星上时间（星时根据毫秒值聚合）
     */
    private boolean accurateSatelliteTime;

    /**
     * 是否显示星时错误数据
     */
    private boolean showErrorSatelliteTimeData;

    /**
     * 是否归一化
     */
    private boolean calcScore;

    /**
     * 算法计算参数ID数组
     */
    private List<Long> algorithmParamIds;

    public static ParamDataQueryConditionDTO makeSbtQuery(List<Long> paramIds, LocalDateTime startTime, LocalDateTime endTime){
        TelemetryTypeEnum[] paramTypes = new TelemetryTypeEnum[]{TelemetryTypeEnum.REALTIME,TelemetryTypeEnum.CAN_REALTIME};
        LocalDateTime[] searchTimeRange= new LocalDateTime[]{startTime,endTime};

        ParamDataQueryConditionDTO queryConditionDTO = new ParamDataQueryConditionDTO();
        queryConditionDTO.setParamIds(paramIds.toArray(new Long[0]));
        queryConditionDTO.setParamTypes(paramTypes);
        queryConditionDTO.setSearchTimeRange(searchTimeRange);
        queryConditionDTO.setTimeType(TimeTypeEnum.SATELLITE_TIME);
        queryConditionDTO.setAccurateSatelliteTime(Boolean.TRUE);

        return  queryConditionDTO;
    }
}
