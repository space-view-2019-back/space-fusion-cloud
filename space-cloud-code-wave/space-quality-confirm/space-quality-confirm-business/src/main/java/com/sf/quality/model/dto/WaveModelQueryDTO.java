package com.sf.quality.model.dto;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.quality.model.entity.BWaveModel;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 型号主表查询请求DTO
 *
 * @author system
 * @since 2025-01-15
 */
@Data
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = false)
public class WaveModelQueryDTO extends Page<BWaveModel> {

    /**
     * 型号编码（模糊查询）
     */
    private String modelCode;

    /**
     * 型号名称（模糊查询）
     */
    private String modelName;

    /**
     * 是否需要所有数据
     */
    private Boolean needAllData =  false;
}
