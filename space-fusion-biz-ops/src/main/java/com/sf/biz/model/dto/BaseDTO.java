package com.sf.biz.model.dto;

import cn.hutool.core.util.ObjectUtil;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "基础DTO，包含数据ID")
@Data
public class BaseDTO {

    /**
     * 数据ID
     */
    @Schema(description = "数据ID，新增时不传，修改时必填")
    protected Long id;


    public boolean isAdd() {
        return ObjectUtil.isNull(id);
    }
}
