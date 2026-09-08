package com.ht.cloud.model.vo.hy;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.ht.cloud.model.bo.BWorkPlansBO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

@Data
@EqualsAndHashCode(callSuper = false)
@Schema(description = "寰宇工作计划结果")
public class ResultWorkPlanVO {

    /**
     * 计划个数
     */
    @Schema(description = "计划个数")
    private Integer number;

    /**
     * 计划列表
     */
    @JsonProperty("taskdata")
    @Schema(description = "计划列表")
    private List<BWorkPlansBO> taskData;
}
