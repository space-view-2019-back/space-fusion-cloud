package com.ht.cloud.model.dto.kpi;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.Data;

@Data
public class QueryKpiIndicatorTemplateDTO extends Page<Object> {
    /**
     * 考核模板名称
     */
    private String name;

    /**
     * 创建人
     */
    private Long userId;

    /**
     * 模板id
     */
    private Long id;

    /**
     * 是否需要所有数据
     */
    private Boolean needAllData =  false;
} 