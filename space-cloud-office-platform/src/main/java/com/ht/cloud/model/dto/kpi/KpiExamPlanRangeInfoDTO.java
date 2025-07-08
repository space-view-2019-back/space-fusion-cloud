package com.ht.cloud.model.dto.kpi;

import com.ht.cloud.model.entity.BKpiExamineRange;
import com.ht.cloud.model.entity.RDataAuth;
import com.sf.core.model.enums.DataAuthEnum;
import com.sf.core.utils.JacksonUtil;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * KPI考核计划范围数据传输对象
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class KpiExamPlanRangeInfoDTO {

    /**
     * 数据ID user=true 就是用户id, user=false 就是部门id
     */
    @NotEmpty
    private List<Long> dataIds;

    /**
     * 是否为用户成员
     */
    private boolean user;

    public List<RDataAuth> transEty(DataAuthEnum dataAuth, Long id) {
        return dataIds.stream().map(item->new RDataAuth(dataAuth,id,item,user)).toList();
    }

}