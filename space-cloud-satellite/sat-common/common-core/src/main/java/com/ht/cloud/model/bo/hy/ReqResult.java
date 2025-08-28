package com.ht.cloud.model.bo.hy;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = false)
public class ReqResult<T> {
    /**
     * 状态
     */
    private Boolean status;

    /**
     * 描述
     */
    private String description;

    /**
     * 数据
     */
    private T data;
}
