package com.ht.cloud.model.dto.template;

import com.ht.cloud.model.enums.TemplateType;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class RemoveTemplateDTO extends QueryTemplateDetailDTO{

    /**
     * ID
     */
    @NotNull
    private Long id;

    /**
     * 模板构造类型
     */
    @NotNull
    private TemplateType type;


}