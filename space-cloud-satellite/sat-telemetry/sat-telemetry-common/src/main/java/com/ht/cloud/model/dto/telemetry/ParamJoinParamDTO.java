package com.ht.cloud.model.dto.telemetry;

import com.ht.cloud.model.dto.TdPageDTO;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class ParamJoinParamDTO extends TdPageDTO<Object> {

    @NotNull
    private Long satelliteId;

    /**
     * [主]参数ID
     */
    @NotNull
    private Long mainParamId;

    /**
     * [从]参数ID集合
     */
    @NotEmpty
    private List<Long> subParamList;

    /**
     * 关联时间(S)
     */
    @Max(value = 300)
    @Min(value = 0)
    private Integer joinTime = 0;

    /**
     * 遥测类型
     */
    @NotNull
    private TelemetryTypeEnum telemetryType;


    public void initJoinTime() {
        setStartTime(getStartTime().minusSeconds(joinTime));
        setEndTime(getEndTime().plusSeconds(joinTime));
        initQuery24();
    }

}
