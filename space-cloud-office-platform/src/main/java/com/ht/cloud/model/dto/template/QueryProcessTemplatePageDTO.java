package com.ht.cloud.model.dto.template;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.enums.TemplateTypeEnum;
import com.ht.cloud.model.entity.BProcessTemplate;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 流程模板列表分页查询参数
 *
 * @author Wh
 * @since 2026-11-10
 */
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class QueryProcessTemplatePageDTO extends Page<BProcessTemplate> {

    /**
     * 系统ID（精确匹配）
     */
    @NotNull
    private Long systemId;

    /**
     * 系统名称（模糊匹配）
     */
    private String systemName;

    /**
     * 模板名称（模糊匹配）
     */
    private String name;

    /**
     * 模板类型
     */
    private TemplateTypeEnum templateType;

}
