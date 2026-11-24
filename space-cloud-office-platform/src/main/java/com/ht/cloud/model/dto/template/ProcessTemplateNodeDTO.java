package com.ht.cloud.model.dto.template;

import com.sf.core.model.enums.SfNodeApplyEnum;
import com.sf.core.model.enums.SfNodeInputEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 流程模板节点参数
 *
 * @author Wh
 * @since 2026-11-10
 */
@Data
public class ProcessTemplateNodeDTO {

    /**
     * 节点ID（新增节点不传，保存时按此ID更新已有节点）
     */
    private Long id;

    /**
     * 节点名称
     */
    @NotBlank(message = "节点名称必填")
    private String nodeName;

    /**
     * 节点类型：0-提交者 1-审批人（单选）2-审批人（多选）3-审批人（默认多个）4-抄送人 5-自定义关联审批 6-自定义关联审批通知 7-远程审批
     */
    @NotNull(message = "节点类型必填")
    private SfNodeInputEnum nodeType;

    /**
     * 审批类型：0-会签 1-或签 2-抄送
     */
    private SfNodeApplyEnum applyType;

    /**
     * 序号
     */
    @NotNull(message = "节点序号必填")
    private Integer sequence;

    /**
     * 是否必填
     */
    private Boolean required;

    /**
     * 默认审批人用户ID列表
     */
    private List<Long> userIds;

    /**
     * 节点确认信息[Json]
     */
    private String confirmInfo;

    /**
     * 用户审批来源
     */
    private String applyKey;

    /**
     * 自动审批
     */
    private Boolean autoApply;

    /**
     * 分组KEY
     */
    private Integer groupKey;

}
