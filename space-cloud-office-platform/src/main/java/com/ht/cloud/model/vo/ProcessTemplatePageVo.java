package com.ht.cloud.model.vo;

import com.ht.cloud.enums.TemplateTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 流程模板分页列表
 *
 * @author Wh
 * @since 2026-11-10
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProcessTemplatePageVo {

    /**
     * 模板ID
     */
    private Long id;

    /**
     * 系统ID
     */
    private Long systemId;

    /**
     * 系统名称
     */
    private String systemName;

    /**
     * 模板名称
     */
    private String name;

    /**
     * 模板类型
     */
    private TemplateTypeEnum type;

    /**
     * 模板子类型
     */
    private Integer subType;

    /**
     * 卡片ID（b_ding_card_config）
     */
    private Long cardId;

    /**
     * 卡片数据
     */
    private String cardData;

    /**
     * 描述
     */
    private String description;

}
