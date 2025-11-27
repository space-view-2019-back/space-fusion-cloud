package com.sf.schedule.model.dto;

import com.sf.form.model.dto.DingTalkProcessNodeSubmitDTO;
import com.sf.schedule.model.enums.ProcessBusTypeEnum;
import com.sf.schedule.model.vo.ProcessConfigInfo;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 流程提交DTO
 * 用于接收前端提交的流程数据
 *
 * @author system
 * @since 2025-01-15
 */
@Data
public class BWaveProcessSubmitDTO {

    /**
     * 系统ID
     */
    @NotNull(message = "系统ID不能为空")
    private Long systemId;

    /**
     * 流程版本ID
     */
    private Long processVersionId;

    /**
     * 业务类型（必填）
     */
    @NotNull(message = "业务类型不能为空")
    private ProcessBusTypeEnum busType;

    /**
     * 业务ID（必填）
     */
    @NotNull(message = "业务ID不能为空")
    private Long busId;

    /**
     * 关联业务ID（如表单ID，必填）
     */
    @NotNull(message = "关联业务ID不能为空")
    private Long refId;

    /**
     * 流程标题
     */
    private String title;

    /**
     * 引用信息JSON
     * 表单数据
     */
    private String refInfo;

    /**
     * 流程发起时生成的卡片数据
     */
    private String cardData;

    /**
     * 钉钉流程节点配置列表
     * 前端筛选过的节点存成流程表的流程节点
     */
    @NotEmpty(message = "钉钉流程节点配置列表不能为空")
    private List<DingTalkProcessNodeSubmitDTO> processNodeConfigList;


    /**
     * 操作人ID
     */
    @NotNull(message = "操作人不能为空")
    private Long operatorId;

    /**
     * 自定义流程ID（非必填）
     * 用于指定自定义流程ID，当提供此配置时，系统生成的流程id为此id
     */
    private Long customProcessId;


    /**
     * 如果是外部传入，则不需要二次查询（非必填）
     */
    private ProcessConfigInfo processConfig;
}
