package com.ht.cloud.model.vo.hy;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.ht.cloud.model.bo.BWorkPlansBO;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

@Data
@EqualsAndHashCode(callSuper = false)
public class ResultWorkPlanVO {

    /**
     * 计划个数
     */
    private Integer number;

    /**
     * 计划列表
     */
    @JsonProperty("taskdata")
    private List<BWorkPlansBO> taskData;
}
