package com.ht.cloud.model.dto.process;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.enums.TemplateTypeEnum;
import com.ht.cloud.model.entity.BOfficialRelease;
import com.ht.cloud.model.entity.BProcess;
import jakarta.validation.constraints.NotNull;
import lombok.*;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class QueryProcessDTO extends Page<BProcess> {

    /**
     * 检索KEY
     */
    private String dataKey;

    /**
     * 系统ID
     */
    @NotNull
    private Long systemId;

    /**
     * 模板ID
     */
    private Long templateId;

    /**
     * 模板类型
     */
    private TemplateTypeEnum templateType;

    /**
     * 类型
     * 1 待我处理
     * 2 我已处理
     * 3 抄送我的
     */
    private int type = 0;

    private Long loginId;

}
