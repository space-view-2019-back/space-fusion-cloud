package com.sf.schedule.model.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.sf.schedule.model.enums.ConditionLogicEnum;
import com.sf.schedule.model.enums.ConditionTypeEnum;
import lombok.Data;

import java.util.List;

/**
 * 条件DTO
 * 用于流程条件节点的单个条件配置
 *
 * @author system
 * @since 2025-01-15
 */
@Data
public class DingTalkConditionDTO {

    /**
     * 父字段ID（存在时，代表是子表的组件，否则不是子表的组件）
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty("parentFieldId")
    private String parentFieldId;

    /**
     * 字段key
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String key;

    /**
     * 条件类型：dingtalk_user, select, inputNumber
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private ConditionTypeEnum type;

    /**
     * 表单字段名
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String label;

    /**
     * 表单字段值（可能是String、Number或List）
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Object value;

    /**
     * 逻辑操作符（根据type和parentFieldId的存在情况有不同的值）
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private ConditionLogicEnum logic;

    /**
     * 是否多选（仅用于type = select时）
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Boolean multiple;

    /**
     * 表单字段选项（用于type = select时）
     */
    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    private List<DingTalkConditionOptionDTO> options;

    /**
     * 用户列表（用于type = dingtalk_user时）
     */
/*    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    @JsonProperty("userList")
    private List<String> userList;*/
}

