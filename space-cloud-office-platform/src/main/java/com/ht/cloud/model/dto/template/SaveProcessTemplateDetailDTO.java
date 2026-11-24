package com.ht.cloud.model.dto.template;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 流程模板详情保存参数
 * 模板基本信息与节点配置按全量覆盖方式保存
 *
 * @author Wh
 * @since 2026-11-10
 */
@Data
public class SaveProcessTemplateDetailDTO {

    /**
     * 模板ID
     */
    @NotNull(message = "模板ID必传")
    private Long templateId;

    /**
     * 节点配置列表（全量覆盖；不传表示不改动节点）
     */
    private List<ProcessTemplateNodeDTO> nodes;

}
