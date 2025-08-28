package com.ht.cloud.model.dto.plan;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.entity.BModel;
import com.ht.cloud.model.enums.PlanTypeEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class QueryModelSelectVO {

    /**
     * 计划类型
     */
    @NotNull
    private PlanTypeEnum planType;

}
