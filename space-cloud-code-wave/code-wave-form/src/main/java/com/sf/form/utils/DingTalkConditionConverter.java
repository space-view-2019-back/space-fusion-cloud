package com.sf.form.utils;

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
            case "dingtalk_actioner_range_condition" -> convertRangeCondition(condition);
            case "dingtalk_table_condition" -> convertTableCondition(condition);
            default -> convertGenericCondition(condition);
        };
    }

    /**
     * 转换部门条件（发起人条件）
     */
    private String convertDeptCondition(Map<String, Object> condition) {
        String paramKey = (String) condition.get("paramKey");
        String paramLabel = (String) condition.get("paramLabel");
        
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> conds = (List<Map<String, Object>>) condition.get("conds");
        
        if (CollectionUtils.isEmpty(conds)) {
            log.debug("发起人条件为空: {}", paramKey);
            return "true";
        }

        // 构建发起人条件表达式
        List<String> condExpressions = conds.stream()
                .map(cond -> {
                    String condType = (String) cond.get("type");
                    String value = (String) cond.get("value");
                    
                    if ("user".equals(condType)) {
                        // 发起人用户ID匹配
                        return String.format("initiator == '%s'", value);
                    } else if ("dept".equals(condType)) {
                        // 发起人部门ID匹配
                        return String.format("initiatorDept == '%s'", value);
                    }
                    return "true";
                })
                .filter(expr -> !"true".equals(expr))
                .collect(Collectors.toList());

        if (condExpressions.isEmpty()) {
            log.debug("发起人条件表达式为空: {}", paramLabel);
            return "true";
        }

        if (condExpressions.size() == 1) {
            return condExpressions.get(0);
        }

        // 多个发起人条件用OR连接
        String result = condExpressions.stream()
                .collect(Collectors.joining(" || ", "(", ")"));
        
        log.debug("发起人条件转换: {} -> {}", paramLabel, result);
        return result;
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
        String expression;
        if (paramValues.size() == 1) {
            expression = String.format("execution.getVariable('%s') == '%s'", paramKey, paramValues.get(0));
        } else {
            // 多个值用IN表达式
            String valueList = paramValues.stream()
                    .map(value -> "'" + value + "'")
                    .collect(Collectors.joining(", "));
            expression = String.format("execution.getVariable('%s') in (%s)", paramKey, valueList);
        }
        
        log.debug("值条件转换: {} -> {}", paramLabel, expression);
        return expression;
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

        String expression;
        if (paramValue == null) {
            expression = String.format("execution.getVariable('%s') != null", paramKey);
        } else {
            expression = String.format("execution.getVariable('%s') == '%s'", paramKey, paramValue.toString());
        }
        
        log.debug("通用条件转换: {} -> {}", paramLabel, expression);
        return expression;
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

    /**
     * 转换数值范围条件
     * 支持：小于、小于等于、等于、大于等于、大于、介于两个数之间
     */
    private String convertRangeCondition(Map<String, Object> condition) {
        String paramKey = (String) condition.get("paramKey");
        String paramLabel = (String) condition.get("paramLabel");
        
        if (!StringUtils.hasText(paramKey)) {
            log.debug("数值范围条件参数键为空: {}", condition);
            return "true";
        }

        // 获取比较操作符
        String key = (String) condition.get("key");
        String lowerBound = (String) condition.get("lowerBound");
        String upperBound = (String) condition.get("upperBound");
        String boundEqual = (String) condition.get("boundEqual");
        String upperBoundEqual = (String) condition.get("upperBoundEqual");

        // 构建条件表达式
        String expression = switch (key) {
            case "lt" -> buildLessThanCondition(paramKey, lowerBound);
            case "le" -> buildLessThanOrEqualCondition(paramKey, upperBoundEqual, boundEqual);
            case "e" -> buildEqualCondition(paramKey, boundEqual);
            case "ge" -> buildGreaterThanOrEqualCondition(paramKey, lowerBound);
            case "gt" -> buildGreaterThanCondition(paramKey, upperBound);
            case "between" -> buildBetweenCondition(paramKey, lowerBound, upperBound);
            default -> {
                log.warn("未知的数值范围条件操作符: {}", key);
                yield "true";
            }
        };

        log.debug("数值范围条件转换: {} -> {}", paramLabel, expression);
        return expression;
    }

    /**
     * 转换表格条件
     * 支持：LISTCONTAIN（包含）、LISTCONTAINNEQ（不包含）
     */
    private String convertTableCondition(Map<String, Object> condition) {
        String paramKey = (String) condition.get("paramKey");
        String paramLabel = (String) condition.get("paramLabel");
        String parentFieldId = (String) condition.get("parentFieldId");
        
        if (!StringUtils.hasText(paramKey)) {
            log.debug("表格条件参数键为空: {}", condition);
            return "true";
        }

        @SuppressWarnings("unchecked")
        Map<String, Object> paramValue = (Map<String, Object>) condition.get("paramValue");
        
        if (paramValue == null) {
            log.debug("表格条件参数值为空: {}", paramKey);
            return "true";
        }

        String opType = (String) paramValue.get("opType");
        @SuppressWarnings("unchecked")
        List<String> opValue = (List<String>) paramValue.get("opValue");

        if (!StringUtils.hasText(opType) || CollectionUtils.isEmpty(opValue)) {
            log.debug("表格条件操作类型或值为空: {}", paramKey);
            return "true";
        }

        // 构建表格条件表达式
        String expression = switch (opType) {
            case "LISTCONTAIN" -> buildTableContainCondition(paramKey, parentFieldId, opValue);
            case "LISTCONTAINNEQ" -> buildTableNotContainCondition(paramKey, parentFieldId, opValue);
            default -> {
                log.warn("未知的表格条件操作类型: {}", opType);
                yield "true";
            }
        };

        log.debug("表格条件转换: {} -> {}", paramLabel, expression);
        return expression;
    }

    /**
     * 构建小于条件
     */
    private String buildLessThanCondition(String paramKey, String value) {
        if (!StringUtils.hasText(value)) {
            return "true";
        }
        return String.format("execution.getVariable('%s') < %s", paramKey, value);
    }

    /**
     * 构建小于等于条件
     */
    private String buildLessThanOrEqualCondition(String paramKey, String upperBoundEqual, String boundEqual) {
        String value = StringUtils.hasText(upperBoundEqual) ? upperBoundEqual : boundEqual;
        if (!StringUtils.hasText(value)) {
            return "true";
        }
        return String.format("execution.getVariable('%s') <= %s", paramKey, value);
    }

    /**
     * 构建等于条件
     */
    private String buildEqualCondition(String paramKey, String value) {
        if (!StringUtils.hasText(value)) {
            return "true";
        }
        return String.format("execution.getVariable('%s') == %s", paramKey, value);
    }

    /**
     * 构建大于等于条件
     */
    private String buildGreaterThanOrEqualCondition(String paramKey, String value) {
        if (!StringUtils.hasText(value)) {
            return "true";
        }
        return String.format("execution.getVariable('%s') >= %s", paramKey, value);
    }

    /**
     * 构建大于条件
     */
    private String buildGreaterThanCondition(String paramKey, String value) {
        if (!StringUtils.hasText(value)) {
            return "true";
        }
        return String.format("execution.getVariable('%s') > %s", paramKey, value);
    }

    /**
     * 构建介于条件
     */
    private String buildBetweenCondition(String paramKey, String lowerBound, String upperBound) {
        if (!StringUtils.hasText(lowerBound) || !StringUtils.hasText(upperBound)) {
            return "true";
        }
        return String.format("execution.getVariable('%s') >= %s && execution.getVariable('%s') <= %s", 
                           paramKey, lowerBound, paramKey, upperBound);
    }

    /**
     * 构建表格包含条件
     */
    private String buildTableContainCondition(String paramKey, String parentFieldId, List<String> values) {
        if (CollectionUtils.isEmpty(values)) {
            return "true";
        }

        // 对于表格字段，需要检查子表中的值
        if (StringUtils.hasText(parentFieldId)) {
            String valueList = values.stream()
                    .map(value -> "'" + value + "'")
                    .collect(Collectors.joining(", "));
            return String.format("execution.getVariable('%s') != null && execution.getVariable('%s').containsAny(%s)", 
                               paramKey, paramKey, valueList);
        } else {
            // 普通字段包含条件
            if (values.size() == 1) {
                return String.format("execution.getVariable('%s') == '%s'", paramKey, values.get(0));
            } else {
                String valueList = values.stream()
                        .map(value -> "'" + value + "'")
                        .collect(Collectors.joining(", "));
                return String.format("execution.getVariable('%s') in (%s)", paramKey, valueList);
            }
        }
    }

    /**
     * 构建表格不包含条件
     */
    private String buildTableNotContainCondition(String paramKey, String parentFieldId, List<String> values) {
        if (CollectionUtils.isEmpty(values)) {
            return "true";
        }

        // 对于表格字段，需要检查子表中的值
        if (StringUtils.hasText(parentFieldId)) {
            String valueList = values.stream()
                    .map(value -> "'" + value + "'")
                    .collect(Collectors.joining(", "));
            return String.format("execution.getVariable('%s') == null || !execution.getVariable('%s').containsAny(%s)", 
                               paramKey, paramKey, valueList);
        } else {
            // 普通字段不包含条件
            if (values.size() == 1) {
                return String.format("execution.getVariable('%s') != '%s'", paramKey, values.get(0));
            } else {
                String valueList = values.stream()
                        .map(value -> "'" + value + "'")
                        .collect(Collectors.joining(", "));
                return String.format("execution.getVariable('%s') not in (%s)", paramKey, valueList);
            }
        }
    }
} 