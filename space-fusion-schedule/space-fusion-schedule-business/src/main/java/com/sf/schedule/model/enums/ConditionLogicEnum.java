package com.sf.schedule.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 条件逻辑操作符枚举
 * 用于钉钉流程条件节点的逻辑操作符定义
 * 
 * @author CodeWave
 * @since 2025-01-01
 */
@Getter
@AllArgsConstructor
public enum ConditionLogicEnum {
    
    // ========== 数字输入框（单表单） ==========
    /**
     * 小于
     */
    LT("lt", "小于", "数字输入框"),
    
    /**
     * 小于等于
     */
    LE("le", "小于等于", "数字输入框"),
    
    /**
     * 等于
     */
    EQ("eq", "等于", "数字输入框"),
    
    /**
     * 大于等于
     */
    GE("ge", "大于等于", "数字输入框"),
    
    /**
     * 大于
     */
    GT("gt", "大于", "数字输入框"),
    
    /**
     * 介于两个数之间
     */
    BETWEEN("between", "介于两个数之间", "数字输入框"),
    
    // ========== 多选框（单表单） ==========
    /**
     * 完全等于
     */
    CONTAINS("contains", "包含", "多选框"),
    
    // ========== 子表.数字输入框 ==========
    /**
     * 其中一个值大于等于
     */
    ANY_GE("anyGe", "其中一个值大于等于", "子表数字输入框"),
    
    /**
     * 其中一个值大于
     */
    ANY_GT("anyGt", "其中一个值大于", "子表数字输入框"),
    
    /**
     * 其中一个值等于
     */
    ANY_EQUALS("anyEquals", "其中一个值等于", "子表数字输入框"),
    
    /**
     * 其中一个值小于
     */
    ANY_LT("anyLt", "其中一个值小于", "子表数字输入框"),
    
    /**
     * 其中一个值小于等于
     */
    ANY_LE("anyLe", "其中一个值小于等于", "子表数字输入框"),
    
    // ========== 子表.单选框 ==========
    /**
     * 其中一个值不等于
     */
    ANY_NOT_EQUALS("anyNotEquals", "其中一个值不等于", "子表单选框"),
    
    // ========== 子表.多选框 ==========
    /**
     * 其中一个值完全匹配
     */
    ANY_MATCH("anyMatch", "其中一个值完全匹配", "子表多选框"),
    
    /**
     * 其中一个值包含
     */
    ANY_CONTAINS("anyContains", "其中一个值包含", "子表多选框"),
    
    /**
     * 其中一个值不包含
     */
    ANY_NOT_CONTAINS("anyNotContains", "其中一个值不包含", "子表多选框");

    @EnumValue
    @JsonValue
    private final String code;
    private final String description;
    private final String category;
    
    /**
     * 根据代码获取枚举
     * 
     * @param code 代码
     * @return 对应的枚举值
     * @throws IllegalArgumentException 如果代码不存在
     */
    @JsonCreator
    public static ConditionLogicEnum fromCode(String code) {
        if (code == null) {
            throw new IllegalArgumentException("逻辑操作符代码不能为空");
        }
        
        for (ConditionLogicEnum logic : values()) {
            if (logic.code.equals(code)) {
                return logic;
            }
        }
        
        throw new IllegalArgumentException("不支持的逻辑操作符: " + code);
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
        
        for (ConditionLogicEnum logic : values()) {
            if (logic.code.equals(code)) {
                return true;
            }
        }
        
        return false;
    }
    
    /**
     * 根据类别获取支持的操作符
     * 
     * @param category 类别
     * @return 支持的操作符数组
     */
    public static ConditionLogicEnum[] getByCategory(String category) {
        if (category == null) {
            return new ConditionLogicEnum[0];
        }
        
        return java.util.Arrays.stream(values())
                .filter(logic -> logic.category.equals(category))
                .toArray(ConditionLogicEnum[]::new);
    }
    
    /**
     * 检查操作符是否属于指定类别
     * 
     * @param category 类别
     * @return 是否属于该类别
     */
    public boolean belongsToCategory(String category) {
        return this.category.equals(category);
    }
}
