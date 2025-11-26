package com.ht.cloud.model.dto.template;

import com.ht.cloud.enums.TemplateTypeEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class QueryProcessTemplateDTO {
    /**
     * 模板类型
     */
    @NotNull
    private TemplateTypeEnum templateType;

    private Integer subTemplateType;

    private Integer groupKey;

    private Long systemId;

    /**
     * 用户(ID)
     */
    private Long loginId;
}
