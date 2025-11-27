package com.sf.schedule.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 条件类型枚举
 * 用于钉钉流程条件节点的类型定义
 * 
 * @author CodeWave
 * @since 2025-01-01
 */
@Getter
@AllArgsConstructor
public enum ConditionTypeEnum {
    
    /**
     * 发起人
     */
    DINGTALK_USER("dingtalk_user", "发起人"),
    
    /**
     * 单选、多选
     */
    SELECT("select", "单选、多选"),
    
    /**
     * 数字输入
     */
    INPUT_NUMBER("inputNumber", "数字输入");

    @EnumValue
    @JsonValue
    private final String code;
    private final String description;
    
    /**
     * 根据代码获取枚举
     * 
     * @param code 代码
     * @return 对应的枚举值
     * @throws IllegalArgumentException 如果代码不存在
     */
    @JsonCreator
    public static ConditionTypeEnum fromCode(String code) {
        if (code == null) {
            throw new IllegalArgumentException("条件类型代码不能为空");
        }
        
        for (ConditionTypeEnum type : values()) {
            if (type.code.equals(code)) {
                return type;
            }
        }
        
        throw new IllegalArgumentException("不支持的条件类型: " + code);
    }
    
    /**
     * 检查代码是否有效
     * 
     * @param code 代码
     * @return 是否有效
     */
    public static boolean isValidCode(String code) {
        if (code == null) {
            return false;
        }
        
        for (ConditionTypeEnum type : values()) {
            if (type.code.equals(code)) {
                return true;
            }
        }
        
        return false;
    }
}
