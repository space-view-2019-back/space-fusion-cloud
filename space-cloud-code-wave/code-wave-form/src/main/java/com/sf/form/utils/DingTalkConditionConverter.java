package com.sf.form.utils;

import com.sf.core.exception.InvalidParamException;
import com.sf.form.model.enums.ConditionLogicEnum;
import com.sf.form.model.enums.ConditionTypeEnum;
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

        try {
            // 使用枚举验证条件类型
            ConditionTypeEnum conditionType = ConditionTypeEnum.fromCode(type);
            
            return switch (conditionType) {
                case DINGTALK_USER -> convertDingTalkUserCondition(condition);
                case SELECT -> convertSelectCondition(condition);
                case INPUT_NUMBER -> convertInputNumberCondition(condition);
            };
        } catch (IllegalArgumentException e) {
            // 不支持的条件类型直接抛出异常
            throw new InvalidParamException("不支持的条件类型: " + type);
        }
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
     * 构建小于条件
     */
    private String buildLessThanCondition(String paramKey, String value) {
        if (!StringUtils.hasText(value)) {
            return "true";
        }
        return String.format("execution.getVariable('%s') &lt; %s", paramKey, value);
    }

    /**
     * 构建小于等于条件
     */
    private String buildLessThanOrEqualCondition(String paramKey, String upperBoundEqual, String boundEqual) {
        String value = StringUtils.hasText(upperBoundEqual) ? upperBoundEqual : boundEqual;
        if (!StringUtils.hasText(value)) {
            return "true";
        }
        return String.format("execution.getVariable('%s') &lt;= %s", paramKey, value);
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
        return String.format("execution.getVariable('%s') &gt;= %s", paramKey, value);
    }

    /**
     * 构建大于条件
     */
    private String buildGreaterThanCondition(String paramKey, String value) {
        if (!StringUtils.hasText(value)) {
            return "true";
        }
        return String.format("execution.getVariable('%s') &gt; %s", paramKey, value);
    }

    /**
     * 构建介于条件
     */
    private String buildBetweenCondition(String paramKey, String lowerBound, String upperBound) {
        if (!StringUtils.hasText(lowerBound) || !StringUtils.hasText(upperBound)) {
            return "true";
        }
        return String.format("execution.getVariable('%s') &gt;= %s && execution.getVariable('%s') &lt;= %s", 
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

    // ========== 新增的条件转换方法 ==========

    /**
     * 转换钉钉用户条件（发起人条件）
     */
    private String convertDingTalkUserCondition(Map<String, Object> condition) {
        String label = (String) condition.get("label");
        Object value = condition.get("value");
        
        if (value == null) {
            log.debug("发起人条件值为空: {}", label);
            return "true";
        }

        // 发起人条件通常直接使用用户ID或部门ID
        String expression = String.format("initiator == '%s'", value.toString());
        
        log.debug("发起人条件转换: {} -> {}", label, expression);
        return expression;
    }

    /**
     * 转换选择条件（单选、多选）
     */
    private String convertSelectCondition(Map<String, Object> condition) {
        String key = (String) condition.get("key");
        String label = (String) condition.get("label");
        Object value = condition.get("value");
        String parentFieldId = (String) condition.get("parentFieldId");
        Boolean multiple = (Boolean) condition.get("multiple");
        String logic = (String) condition.get("logic");

        if (!StringUtils.hasText(key) || value == null) {
            log.debug("选择条件参数不完整: {}", label);
            return "true";
        }

        try {
            // 验证逻辑操作符
            ConditionLogicEnum logicEnum = ConditionLogicEnum.fromCode(logic);
            
            // 判断是否为子表单
            if (StringUtils.hasText(parentFieldId)) {
                return convertSubFormSelectCondition(key, label, value, multiple, logicEnum);
            } else {
                return convertFormSelectCondition(key, label, value, multiple, logicEnum);
            }
        } catch (IllegalArgumentException e) {
            throw new InvalidParamException("不支持的选择条件逻辑操作符: " + logic + ", 条件: " + label, e);
        }
    }

    /**
     * 转换数字输入条件
     */
    private String convertInputNumberCondition(Map<String, Object> condition) {
        String key = (String) condition.get("key");
        String label = (String) condition.get("label");
        Object value = condition.get("value");
        String parentFieldId = (String) condition.get("parentFieldId");
        String logic = (String) condition.get("logic");

        if (!StringUtils.hasText(key) || value == null) {
            log.debug("数字输入条件参数不完整: {}", label);
            return "true";
        }

        try {
            // 验证逻辑操作符
            ConditionLogicEnum logicEnum = ConditionLogicEnum.fromCode(logic);
            
            // 判断是否为子表单
            if (StringUtils.hasText(parentFieldId)) {
                return convertSubFormNumberCondition(key, label, value, logicEnum);
            } else {
                return convertFormNumberCondition(key, label, value, logicEnum);
            }
        } catch (IllegalArgumentException e) {
            throw new InvalidParamException("不支持的数字输入条件逻辑操作符: " + logic + ", 条件: " + label, e);
        }
    }

    /**
     * 转换表单选择条件（非子表单）
     */
    private String convertFormSelectCondition(String key, String label, Object value, Boolean multiple, ConditionLogicEnum logic) {
        String expression;
        
        if (Boolean.TRUE.equals(multiple)) {
            // 多选条件
            if (value instanceof List) {
                @SuppressWarnings("unchecked")
                List<String> values = (List<String>) value;
                if (CollectionUtils.isEmpty(values)) {
                    return "true";
                }
                
                switch (logic) {
                    case CONTAINS -> {
                        // 包含：检查表单值是否包含任一选项
                        String valueList = values.stream()
                                .map(v -> "'" + v + "'")
                                .collect(Collectors.joining(", "));
                        expression = String.format("execution.getVariable('%s') != null && execution.getVariable('%s').containsAny(%s)", 
                                                 key, key, valueList);
                    }
                    default -> {
                        throw new InvalidParamException("多选条件不支持逻辑操作符: " + logic.getCode());
                    }
                }
            } else {
                throw new InvalidParamException("多选条件的值必须是列表类型");
            }
        } else {
            // 单选条件
            switch (logic) {
                case EQ -> {
                    expression = String.format("execution.getVariable('%s') == '%s'", key, value.toString());
                }
                default -> {
                    throw new InvalidParamException("单选条件不支持逻辑操作符: " + logic.getCode());
                }
            }
        }
        
        log.debug("表单选择条件转换: {} -> {}", label, expression);
        return expression;
    }

    /**
     * 转换子表单选择条件
     */
    private String convertSubFormSelectCondition(String key, String label, Object value, Boolean multiple, ConditionLogicEnum logic) {
        String expression;
        
        if (Boolean.TRUE.equals(multiple)) {
            // 子表多选条件
            if (value instanceof List) {
                @SuppressWarnings("unchecked")
                List<String> values = (List<String>) value;
                if (CollectionUtils.isEmpty(values)) {
                    return "true";
                }
                
                switch (logic) {
                    case ANY_MATCH -> {
                        // 其中一个值完全匹配
                        String valueList = values.stream()
                                .map(v -> "'" + v + "'")
                                .collect(Collectors.joining(", "));
                        expression = String.format("execution.getVariable('%s') != null && execution.getVariable('%s').containsAny(%s)", 
                                                 key, key, valueList);
                    }
                    case ANY_CONTAINS -> {
                        // 其中一个值包含
                        String valueList = values.stream()
                                .map(v -> "'" + v + "'")
                                .collect(Collectors.joining(", "));
                        expression = String.format("execution.getVariable('%s') != null && execution.getVariable('%s').containsAny(%s)", 
                                                 key, key, valueList);
                    }
                    case ANY_NOT_CONTAINS -> {
                        // 其中一个值不包含
                        String valueList = values.stream()
                                .map(v -> "'" + v + "'")
                                .collect(Collectors.joining(", "));
                        expression = String.format("execution.getVariable('%s') == null || !execution.getVariable('%s').containsAny(%s)", 
                                                 key, key, valueList);
                    }
                    default -> {
                        throw new InvalidParamException("子表多选条件不支持逻辑操作符: " + logic.getCode());
                    }
                }
            } else {
                throw new InvalidParamException("子表多选条件的值必须是列表类型");
            }
        } else {
            // 子表单选条件
            switch (logic) {
                case ANY_EQUALS -> {
                    expression = String.format("execution.getVariable('%s') != null && execution.getVariable('%s').contains('%s')", 
                                             key, key, value.toString());
                }
                case ANY_NOT_EQUALS -> {
                    expression = String.format("execution.getVariable('%s') == null || !execution.getVariable('%s').contains('%s')", 
                                             key, key, value.toString());
                }
                default -> {
                    throw new InvalidParamException("子表单选条件不支持逻辑操作符: " + logic.getCode());
                }
            }
        }
        
        log.debug("子表单选择条件转换: {} -> {}", label, expression);
        return expression;
    }

    /**
     * 转换表单数字条件（非子表单）
     */
    private String convertFormNumberCondition(String key, String label, Object value, ConditionLogicEnum logic) {
        String expression;
        
        switch (logic) {
            case LT -> {
                expression = String.format("execution.getVariable('%s') &lt; %s", key, value.toString());
            }
            case LE -> {
                expression = String.format("execution.getVariable('%s') &lt;= %s", key, value.toString());
            }
            case EQ -> {
                expression = String.format("execution.getVariable('%s') == %s", key, value.toString());
            }
            case GE -> {
                expression = String.format("execution.getVariable('%s') &gt;= %s", key, value.toString());
            }
            case GT -> {
                expression = String.format("execution.getVariable('%s') &gt; %s", key, value.toString());
            }
            case BETWEEN -> {
                // 介于两个数之间需要特殊处理，这里假设value是一个包含两个值的数组
                if (value instanceof List) {
                    @SuppressWarnings("unchecked")
                    List<Object> values = (List<Object>) value;
                    if (values.size() >= 2) {
                        expression = String.format("execution.getVariable('%s') &gt;= %s && execution.getVariable('%s') &lt;= %s", 
                                                 key, values.get(0).toString(), key, values.get(1).toString());
                    } else {
                        throw new InvalidParamException("介于条件需要两个数值");
                    }
                } else {
                    throw new InvalidParamException("介于条件的值必须是列表类型");
                }
            }
            default -> {
                throw new InvalidParamException("表单数字条件不支持逻辑操作符: " + logic.getCode());
            }
        }
        
        log.debug("表单数字条件转换: {} -> {}", label, expression);
        return expression;
    }

    /**
     * 转换子表单数字条件
     */
    private String convertSubFormNumberCondition(String key, String label, Object value, ConditionLogicEnum logic) {
        String expression;
        
        switch (logic) {
            case ANY_GE -> {
                expression = String.format("execution.getVariable('%s') != null && execution.getVariable('%s').stream().anyMatch(v -> v &gt;= %s)", 
                                         key, key, value.toString());
            }
            case ANY_GT -> {
                expression = String.format("execution.getVariable('%s') != null && execution.getVariable('%s').stream().anyMatch(v -> v &gt; %s)", 
                                         key, key, value.toString());
            }
            case ANY_EQUALS -> {
                expression = String.format("execution.getVariable('%s') != null && execution.getVariable('%s').stream().anyMatch(v -> v == %s)", 
                                         key, key, value.toString());
            }
            case ANY_LT -> {
                expression = String.format("execution.getVariable('%s') != null && execution.getVariable('%s').stream().anyMatch(v -> v &lt; %s)", 
                                         key, key, value.toString());
            }
            case ANY_LE -> {
                expression = String.format("execution.getVariable('%s') != null && execution.getVariable('%s').stream().anyMatch(v -> v &lt;= %s)", 
                                         key, key, value.toString());
            }
            default -> {
                throw new InvalidParamException("子表数字条件不支持逻辑操作符: " + logic.getCode());
            }
        }
        
        log.debug("子表单数字条件转换: {} -> {}", label, expression);
        return expression;
    }
} 