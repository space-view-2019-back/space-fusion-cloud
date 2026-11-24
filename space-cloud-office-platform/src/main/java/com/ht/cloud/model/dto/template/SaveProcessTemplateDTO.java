package com.ht.cloud.model.dto.template;

import com.ht.cloud.enums.TemplateTypeEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 新增流程模板参数
 *
 * @author Wh
 * @since 2026-11-10
 */
@Data
public class SaveProcessTemplateDTO {

    /**
     * 系统ID
     */
    @NotNull(message = "系统ID必传")
    private Long systemId;

    /**
     * 系统名称
     */
    private String systemName;

    /**
     * 模板名称
     */
    @NotBlank(message = "模板名称必填")
    private String name;

    /**
     * 模板类型
     */
    @NotNull(message = "模板类型必传")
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

    /**
     * 节点配置列表（可选，按 sequence 升序）
     */
    private List<ProcessTemplateNodeDTO> nodes;

}
