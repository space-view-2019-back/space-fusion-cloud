package com.sf.core.model.vo.resource;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ResourceApiVo {

    /**
     * API路径
     */
    private String api;

    /**
     * 关联卫星
     */
    @NotNull
    private Boolean rs;

}
