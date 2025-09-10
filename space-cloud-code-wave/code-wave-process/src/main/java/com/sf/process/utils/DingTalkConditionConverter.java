package com.sf.process.utils;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 钉钉条件转换器
 * 将钉钉流程中的复杂条件转换为Flowable可理解的条件表达式
 *
 * @author system
 * @since 2025-01-15
 */
@Slf4j
@Component
public class DingTalkConditionConverter {

    /**
     * 转换钉钉条件为BPMN条件表达式
     *
     * @param conditions 钉钉条件数组 List<List<Map<String, Object>>>
     * @return 转换后的条件表达式字符串
     */
    public String convertConditions(List<List<Map<String, Object>>> conditions) {
        if (CollectionUtils.isEmpty(conditions)) {
            log.debug("条件为空，返回默认条件表达式");
            return "${true}";
        }

        // 处理条件组（OR关系）
        List<String> orConditions = conditions.stream()
                .map(this::convertConditionGroup)
                .filter(StringUtils::hasText)
                .collect(Collectors.toList());

        if (orConditions.isEmpty()) {
            log.debug("所有条件组都为空，返回默认条件表达式");
            return "${true}";
        }

        if (orConditions.size() == 1) {
            return "${" + orConditions.get(0) + "}";
        }

        // 多个条件组用OR连接
        String expression = orConditions.stream()
                .collect(Collectors.joining(" || ", "(", ")"));
        
        log.debug("生成的条件表达式: {}", expression);
        return "${" + expression + "}";
    }

    /**
     * 转换单个条件组（AND关系）
     *
     * @param conditionGroup 条件组
     * @return 条件表达式
     */
    private String convertConditionGroup(List<Map<String, Object>> conditionGroup) {
        if (CollectionUtils.isEmpty(conditionGroup)) {
            return "";
        }

        // 处理条件组内的条件（AND关系）
        List<String> andConditions = conditionGroup.stream()
                .map(this::convertSingleCondition)
                .filter(StringUtils::hasText)
                .collect(Collectors.toList());

        if (andConditions.isEmpty()) {
            return "";
        }

        if (andConditions.size() == 1) {
            return andConditions.get(0);
        }

        // 多个条件用AND连接
        return andConditions.stream()
                .collect(Collectors.joining(" && ", "(", ")"));
    }

    /**
     * 转换单个条件
     *
     * @param condition 单个条件
     * @return 条件表达式
     */
    private String convertSingleCondition(Map<String, Object> condition) {
        if (condition == null || condition.isEmpty()) {
            return "";
        }

        String type = (String) condition.get("type");
        if (!StringUtils.hasText(type)) {
            log.warn("条件类型为空: {}", condition);
            return "";
        }

        return switch (type) {
            case "dingtalk_actioner_dept_condition" -> convertDeptCondition(condition);
            case "dingtalk_actioner_value_condition" -> convertValueCondition(condition);
            case "dingtalk_actioner_dept_component_condition" -> convertDeptComponentCondition(condition);
            default -> convertGenericCondition(condition);
        };
    }

    /**
     * 转换部门条件
     */
    private String convertDeptCondition(Map<String, Object> condition) {
        String paramKey = (String) condition.get("paramKey");
        String paramLabel = (String) condition.get("paramLabel");
        
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> conds = (List<Map<String, Object>>) condition.get("conds");
        
        if (CollectionUtils.isEmpty(conds)) {
            log.debug("部门条件为空: {}", paramKey);
            return "true";
        }

        // 构建部门条件表达式
        List<String> condExpressions = conds.stream()
                .map(cond -> {
                    String condType = (String) cond.get("type");
                    String value = (String) cond.get("value");
                    
                    if ("user".equals(condType)) {
                        return String.format("initiator == '%s'", value);
                    } else if ("dept".equals(condType)) {
                        return String.format("initiatorDept == '%s'", value);
                    }
                    return "true";
                })
                .collect(Collectors.toList());

        if (condExpressions.size() == 1) {
            return condExpressions.get(0);
        }

        return condExpressions.stream()
                .collect(Collectors.joining(" || ", "(", ")"));
    }

    /**
     * 转换值条件
     */
    private String convertValueCondition(Map<String, Object> condition) {
        String paramKey = (String) condition.get("paramKey");
        String paramLabel = (String) condition.get("paramLabel");
        
        @SuppressWarnings("unchecked")
        List<String> paramValues = (List<String>) condition.get("paramValues");
        
        if (CollectionUtils.isEmpty(paramValues)) {
            log.debug("值条件为空: {}", paramKey);
            return "true";
        }

        // 构建值条件表达式
        if (paramValues.size() == 1) {
            return String.format("execution.getVariable('%s') == '%s'", paramKey, paramValues.get(0));
        }

        // 多个值用IN表达式
        String valueList = paramValues.stream()
                .map(value -> "'" + value + "'")
                .collect(Collectors.joining(", "));
        
        return String.format("execution.getVariable('%s') in (%s)", paramKey, valueList);
    }

    /**
     * 转换部门组件条件
     */
    private String convertDeptComponentCondition(Map<String, Object> condition) {
        // 类似部门条件处理
        return convertDeptCondition(condition);
    }

    /**
     * 转换通用条件
     */
    private String convertGenericCondition(Map<String, Object> condition) {
        String paramKey = (String) condition.get("paramKey");
        String paramLabel = (String) condition.get("paramLabel");
        Object paramValue = condition.get("paramValue");
        
        if (!StringUtils.hasText(paramKey)) {
            log.debug("通用条件参数键为空: {}", condition);
            return "true";
        }

        if (paramValue == null) {
            return String.format("execution.getVariable('%s') != null", paramKey);
        }

        return String.format("execution.getVariable('%s') == '%s'", paramKey, paramValue.toString());
    }

    /**
     * 获取条件描述（用于日志和调试）
     */
    public String getConditionDescription(List<List<Map<String, Object>>> conditions) {
        if (CollectionUtils.isEmpty(conditions)) {
            return "无条件";
        }

        return conditions.stream()
                .map(this::getConditionGroupDescription)
                .collect(Collectors.joining(" 或者 ", "(", ")"));
    }

    private String getConditionGroupDescription(List<Map<String, Object>> conditionGroup) {
        if (CollectionUtils.isEmpty(conditionGroup)) {
            return "空条件";
        }

        return conditionGroup.stream()
                .map(cond -> {
                    String type = (String) cond.get("type");
                    String paramLabel = (String) cond.get("paramLabel");
                    return StringUtils.hasText(paramLabel) ? paramLabel : type;
                })
                .collect(Collectors.joining(" 且 ", "(", ")"));
    }
} 