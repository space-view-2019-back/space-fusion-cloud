package com.sf.form.model.dto;

import cn.hutool.core.collection.CollectionUtil;
import com.sf.core.exception.InvalidParamException;
import com.sf.form.model.enums.ProcessBusTypeEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.experimental.Accessors;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 流程审批提交DTO
 * 支持低代码表单的主表和子表数据提交
 *
 * @author system
 * @since 2025-01-01
 */
@Data
@Accessors(chain = true)
public class ProcessApprovalSubmitDTO {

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
     * 主表数据（可选）
     * key: 字段名，value: 字段值
     * 注意：对于低代码业务，此字段用于组装variables参数
     */
    private Map<String, Object> mainTableData;

    /**
     * 子表数据（可选）
     * key: 子表名称，value: 子表数据列表
     * 每个子表数据是一个Map，key是字段名，value是字段值
     * 注意：对于低代码业务，此字段用于组装variables参数
     */
    private Map<String, List<Map<String, Object>>> subTableData;

    /**
     * 申请理由或备注（可选）
     */
    private String reason;

    /**
     * 紧急程度（可选）
     * 1-普通，2-紧急，3-非常紧急
     */
    private Integer urgencyLevel = 1;

    /**
     * 抄送人员ID列表（可选）
     */
    private List<Long> ccUserIds;

    /**
     * 是否草稿模式（可选，默认false）
     * true: 仅保存数据不启动流程
     * false: 保存数据并立即启动流程
     */
    private Boolean isDraft = false;

    /**
     * 当前用户ID
     * 用于记录当前用户ID，用于记录审批记录
     */
    private Long currentUserId;

    /**
     * 引用信息JSON（必传）
     * 包含审批记录的引用信息，用于前端展示
     * 格式：{"busType":"LOW_CODE_BUSINESS","refId":123,"reason":"申请理由","urgencyLevel":1,"ccUserIds":[1,2,3],"isDraft":false,"submitTime":"2025-01-15 09:30:00"}
     */
    private String refInfo;

    /**
     * 钉钉流程节点配置列表（可选）
     * 用于指定审批流程的节点配置，所有节点都在同一层级
     * 当提供此配置时，系统会根据配置启动对应的审批流程
     */
    private List<DingTalkProcessNodeSubmitDTO> processNodeConfigList;

    /**
     * 校验
     */
    public void valid() {
        if(Objects.isNull(this.currentUserId)){
            throw new InvalidParamException("当前用户ID不能为空");
        }
        // 移除对低代码业务主表数据的强制校验，因为现在数据组装逻辑在submitApproval方法中处理
        if(ProcessBusTypeEnum.LOW_CODE_BUSINESS.equals(this.busType)){
            // 低代码业务强校验主表
            if(CollectionUtil.isEmpty(this.mainTableData)){
                throw new InvalidParamException("表单设计器关联流程，主表数据不能为空");
            }
            // 校验节点配置列表
            if(CollectionUtil.isEmpty(this.processNodeConfigList)){
                throw new InvalidParamException("流程节点配置不能为空");
            }
        }
    }
} 