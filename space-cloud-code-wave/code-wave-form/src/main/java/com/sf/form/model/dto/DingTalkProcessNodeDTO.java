package com.sf.form.model.dto;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import com.sf.form.model.enums.DingTalkNodeTypeEnum;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 钉钉流程节点DTO
 *
 * @author system
 * @since 2025-01-15
 */
@Data
public class DingTalkProcessNodeDTO {

    /**
     * 节点类型：start, approver, route, condition, notifier
     */
    @NotNull(message = "节点类型不能为空")
    private DingTalkNodeTypeEnum type;

    /**
     * 节点名称
     */
    private String name;

    /**
     * 节点ID
     */
    @NotNull(message = "节点ID不能为空")
    @Pattern(regexp = "\\d+", message = "节点ID必须为数字")
    private String nodeId;

    /**
     * 前一个节点ID
     */
    @Pattern(regexp = "\\d+", message = "前一个节点ID必须为数字")
    private String prevId;

    /**
     * 是否默认名称
     */
    private Boolean isDefaultName;

    /**
     * 是否默认条件
     */
    private Boolean isdefault;

    /**
     * 节点属性
     */
    private Map<String, Object> properties;

    /**
     * 子节点
     */
    private DingTalkProcessNodeDTO childNode;

    /**
     * 条件节点列表（用于route类型节点）
     */
    private List<DingTalkProcessNodeDTO> conditionNodes;

    /**
     * 当前节点可配置的表单属性
     */
    private List<DingTalkProcessNodeFormPropertiesEditPerm> formEditPermPropertiesList;


    /**
     * 自校验
     */
    public void valid() {
        // 递归校验
        valid(this);
    }

    public void valid(DingTalkProcessNodeDTO processJsonParam) {
        List<DingTalkProcessNodeFormPropertiesEditPerm> permPropertiesList = processJsonParam.getFormEditPermPropertiesList();
        if(CollectionUtil.isNotEmpty(permPropertiesList)){
            if(permPropertiesList.stream().anyMatch(dingTalkProcessNodeFormPropertiesEditPerm -> StrUtil.isBlank(dingTalkProcessNodeFormPropertiesEditPerm.getTableName()))){
                throw new RuntimeException("表单字段权限配置表名不能为空");
            }
            if(permPropertiesList.stream().anyMatch(dingTalkProcessNodeFormPropertiesEditPerm -> StrUtil.isBlank(dingTalkProcessNodeFormPropertiesEditPerm.getFieldName()))){
                throw new RuntimeException("表单字段权限配置字段名不能为空");
            }
        }
        if(Objects.nonNull(processJsonParam.getChildNode())){
            valid(processJsonParam.getChildNode());
        }
        if(CollectionUtil.isNotEmpty(processJsonParam.getConditionNodes())){
            processJsonParam.getConditionNodes().forEach(dingTalkProcessNodeDTO -> valid(dingTalkProcessNodeDTO));
        }
    }
} 