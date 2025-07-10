package com.ht.cloud.model.dto.kpi;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.enums.KpiQueryUserDetailTypeEnum;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QueryKpiUserDetailDTO{

    /**
     * id
     */
    @NotNull(message = "id不能为空")
    private Long id;

    /**
     * 查询类型
     */
    @NotNull(message = "查询类型不能为空")
    private KpiQueryUserDetailTypeEnum queryType = KpiQueryUserDetailTypeEnum.SCORE;

}
