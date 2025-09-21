package com.ht.cloud.model.dto.kpi;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.entity.BKpiIndicator;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class QueryKpiIndicatorDTO extends Page<BKpiIndicator> {
    
    /**
     * 指标名称
     */
    private String name;
    
    /**
     * 指标编号
     */
    private String code;
    
    /**
     * 指标分类ID
     */
    private Long categoryId;
    
    /**
     * 指标性质: 0-定量, 1-定性
     */
    private Integer type;

    /**
     * 用户ID
     */
    private Long userId;

} 