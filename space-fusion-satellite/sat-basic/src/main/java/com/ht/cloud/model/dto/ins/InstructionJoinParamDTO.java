package com.ht.cloud.model.dto.ins;

import com.ht.cloud.model.dto.QueryParamDataDTO;
import com.ht.cloud.model.dto.TdPageDTO;
import com.ht.cloud.model.entity.RTelemetryPlanInstruction;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class InstructionJoinParamDTO extends TdPageDTO<RTelemetryPlanInstruction> {

    private static final long serialVersionUID = 1L;

    /**
     * 卫星ID
     */
    @NotNull
    private Long satelliteId;

    /**
     * 指令ID集合
     */
    @NotEmpty
    private List<Long> instructionIds;

    /**
     * 参数ID集合
     */
    @NotEmpty
    private List<Long> paramIds;

    /**
     * 关联时间
     */
    @Max(value = 180)
    @Min(value = 0)
    private Integer joinTime = 0;

    /**
     * 是否为系统指令
     */
    private boolean systemInstruction;


    public void initJoinTime() {
        setStartTime(getStartTime().minusSeconds(joinTime));
        setEndTime(getEndTime().plusSeconds(joinTime));
        initQuery24();
    }

    public QueryParamDataDTO transQuery() {
        return new QueryParamDataDTO(paramIds, getStartTime(), getEndTime(), getTimeType());
    }

}
