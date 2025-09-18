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
     * 自定义扩展参数（可选）
     * 用于存储业务特定的扩展信息
     */
    private Map<String, Object> extParams;

    /**
     * 是否草稿模式（可选，默认false）
     * true: 仅保存数据不启动流程
     * false: 保存数据并立即启动流程
     */
    private Boolean isDraft = false;

    /**
     * 定时启动时间（可选）
     * 如果设置了该时间，流程会在指定时间自动启动
     * 格式：yyyy-MM-dd HH:mm:ss
     */
    private String scheduledStartTime;

    /**
     * 当前用户ID
     * 用于记录当前用户ID，用于记录审批记录
     */
    private Long currentUserId;

    /**
     * 表单设计JSON（可选）
     * 包含低代码表单的完整设计信息，用于前端展示
     * 注意：此字段由外部传入，不在此DTO中定义具体结构
     */
    private String formDesignJson;

    /**
     * 表单数据JSON（可选）
     * 包含表单的完整数据信息，用于前端展示
     * 注意：此字段由外部传入，不在此DTO中定义具体结构
     */
    private String formDataJson;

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
            if(CollectionUtil.isNotEmpty(this.mainTableData)){
                throw new InvalidParamException("表单设计器关联流程，主表数据不能为空");
            }
        }
    }
} 