package com.sf.form.model.dto;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import com.sf.core.exception.InvalidParamException;
import com.sf.form.model.enums.ProcessFormPropertiesEditPermTypeEnum;
import com.sf.form.model.enums.DingTalkNodeTypeEnum;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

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
    private DingTalkProcessNodePropertiesDTO properties;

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
               throw new InvalidParamException("表单字段权限配置表名不能为空");
            }
            if(permPropertiesList.stream().anyMatch(dingTalkProcessNodeFormPropertiesEditPerm -> StrUtil.isBlank(dingTalkProcessNodeFormPropertiesEditPerm.getFieldName()))){
               throw new InvalidParamException("表单字段权限配置字段名不能为空");
            }
        }
        if(Objects.nonNull(processJsonParam.getChildNode())){
            valid(processJsonParam.getChildNode());
        }
        if(CollectionUtil.isNotEmpty(processJsonParam.getConditionNodes())){
            processJsonParam.getConditionNodes().forEach(dingTalkProcessNodeDTO -> valid(dingTalkProcessNodeDTO));
        }
    }

    /**
     * 获取所有可配置的表单属性
     */
    public List<DingTalkProcessNodeFormPropertiesEditPerm> findAllFormEditPermPropertiesList(String currentNodeId){
        List<DingTalkProcessNodeFormPropertiesEditPerm> allFormEditPermPropertiesList = new ArrayList<>();
        findAllFormEditPermPropertiesList(currentNodeId, allFormEditPermPropertiesList, this);
        return allFormEditPermPropertiesList;
    }

    /**
     * 递归获取所有可配置的表单属性
     */
    public void findAllFormEditPermPropertiesList(String currentNodeId, List<DingTalkProcessNodeFormPropertiesEditPerm> allFormEditPermPropertiesList, DingTalkProcessNodeDTO processJsonParam){
        if(currentNodeId.equals(processJsonParam.getNodeId()) && CollectionUtil.isNotEmpty(processJsonParam.formEditPermPropertiesList)){
            allFormEditPermPropertiesList.addAll(processJsonParam.formEditPermPropertiesList);
        }
        if(currentNodeId.equals(processJsonParam.getNodeId()) && Objects.nonNull(processJsonParam.getChildNode())){
            findAllFormEditPermPropertiesList(currentNodeId, allFormEditPermPropertiesList, processJsonParam.getChildNode());
        }
        if(currentNodeId.equals(processJsonParam.getNodeId()) && CollectionUtil.isNotEmpty(processJsonParam.getConditionNodes())){
            processJsonParam.getConditionNodes().forEach(dingTalkProcessNodeDTO ->
                    findAllFormEditPermPropertiesList(currentNodeId, allFormEditPermPropertiesList, dingTalkProcessNodeDTO));
        }
    }

    /**
     * 获取所有可配置的表单属性 key=tableName+fieldName value=type
     */
    public Map<String, ProcessFormPropertiesEditPermTypeEnum> findAllFormEditPermPropertiesMap(String currentNodeId){
        List<DingTalkProcessNodeFormPropertiesEditPerm> allFormEditPermPropertiesList = this.findAllFormEditPermPropertiesList(currentNodeId);
        if(CollectionUtil.isEmpty(allFormEditPermPropertiesList)){
            return new HashMap<>();
        }
        return allFormEditPermPropertiesList.stream().collect(
                Collectors.toMap(
                        dingTalkProcessNodeFormPropertiesEditPerm ->
                                dingTalkProcessNodeFormPropertiesEditPerm.getTableName() + "." + dingTalkProcessNodeFormPropertiesEditPerm.getFieldName(),
                        DingTalkProcessNodeFormPropertiesEditPerm::getType
                )
        );
    }
} 