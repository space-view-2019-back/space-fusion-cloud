package com.sf.basic.model.dto.sys;

import cn.hutool.core.util.ObjectUtil;
import com.sf.basic.model.entity.BSystem;
import com.sf.basic.model.enums.ResourceRelateTypeEnum;
import com.sf.basic.model.enums.SystemStatusEnum;
import com.sf.core.model.enums.BooleanFlagEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class SaveSystemInfoDTO {

    /**
     * id
     */
    private Long id;

    /**
     * 系统名称
     */
    @NotBlank
    private String name;

    /**
     * SVG信息
     */
    @NotBlank
    private String svg;

    /**
     * 关联类型（0:未关联,1-卫星；2-卫星分系统,）
     */
    @NotNull
    private ResourceRelateTypeEnum relatedType;

    /**
     * 描述
     */
    @NotBlank
    private String description;

    /**
     * 是否为公用
     */
    @NotNull
    private BooleanFlagEnum pubFlag;

    /**
     * 序号
     */
    @NotNull
    private Integer sort;

    /**
     * 系统代号
     */
    @NotBlank
    private String sysCode;

    public BSystem transEty() {
        return new BSystem(id, name, svg, relatedType, description, pubFlag, sysCode,sort);
    }

}
