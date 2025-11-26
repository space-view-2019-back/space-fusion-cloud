package com.sf.biz.model.dto;

import cn.hutool.core.util.ObjectUtil;
import lombok.Data;

@Data
public class BaseDTO {

    /**
     * 数据ID
     */
    protected Long id;


    public boolean isAdd() {
        return ObjectUtil.isNull(id);
    }
}
