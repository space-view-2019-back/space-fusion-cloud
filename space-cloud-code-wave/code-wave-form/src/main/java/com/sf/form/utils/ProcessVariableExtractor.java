package com.sf.form.utils;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sf.form.model.dto.DingTalkProcessNodeDTO;
import com.sf.form.model.vo.ProcessConfigInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 流程变量提取器
 * 从流程配置中提取必要的变量信息，用于组装variables参数
 *
 * @author system
 * @since 2025-01-15
 */
@Slf4j
@Component
public class ProcessVariableExtractor {

    private final ObjectMapper objectMapper;

    // 用于匹配execution.getVariable('xxx')的正则表达式
    private static final Pattern VARIABLE_PATTERN = Pattern.compile("execution\\.getVariable\\('([^']+)'\\)");

    public ProcessVariableExtractor(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * 从流程配置中提取必要的变量列表
     *
     * @param processConfig 流程配置信息
     * @return 必要的变量名集合
     */
    public Set<String> extractRequiredVariables(ProcessConfigInfo processConfig) {
        Set<String> requiredVariables = new HashSet<>();
        
        if (processConfig == null) {
            log.debug("流程配置为空，返回空变量集合");
            return requiredVariables;
        }

        try {
            // 1. 从BPMN XML中提取变量
            if (StringUtils.hasText(processConfig.getBpmnXml())) {
                Set<String> bpmnVariables = extractVariablesFromBpmnXml(processConfig.getBpmnXml());
                requiredVariables.addAll(bpmnVariables);
            }

            // 注释掉，目前只从xml中提取变量，目的是flowable设计和获取流程变量一致
            // 2. 从流程JSON中提取变量
/*            if (StringUtils.hasText(processConfig.getProcessJson())) {
                Set<String> jsonVariables = extractVariablesFromProcessJson(processConfig.getProcessJson());
                requiredVariables.addAll(jsonVariables);
            }*/

            log.debug("从流程配置中提取到{}个必要变量: {}", requiredVariables.size(), requiredVariables);
            return requiredVariables;

        } catch (Exception e) {
            log.error("提取流程变量失败", e);
            return requiredVariables;
        }
    }

    /**
     * 从BPMN XML中提取变量
     */
    private Set<String> extractVariablesFromBpmnXml(String bpmnXml) {
        Set<String> variables = new HashSet<>();
        
        if (!StringUtils.hasText(bpmnXml)) {
            return variables;
        }

        try {
            // 使用正则表达式匹配execution.getVariable('xxx')模式
            Matcher matcher = VARIABLE_PATTERN.matcher(bpmnXml);
            while (matcher.find()) {
                String variableName = matcher.group(1);
                if (StringUtils.hasText(variableName)) {
                    variables.add(variableName);
                }
            }

            log.debug("从BPMN XML中提取到{}个变量: {}", variables.size(), variables);
            return variables;

        } catch (Exception e) {
            log.error("从BPMN XML提取变量失败", e);
            return variables;
        }
    }

    /**
     * 从流程JSON中提取变量
     */
    private Set<String> extractVariablesFromProcessJson(String processJson) {
        Set<String> variables = new HashSet<>();
        
        if (!StringUtils.hasText(processJson)) {
            return variables;
        }

        try {
            // 解析流程JSON
            DingTalkProcessNodeDTO processNode = objectMapper.readValue(processJson, DingTalkProcessNodeDTO.class);
            
            // 递归遍历流程节点，提取条件中的变量
            extractVariablesFromNode(processNode, variables);

            log.debug("从流程JSON中提取到{}个变量: {}", variables.size(), variables);
            return variables;

        } catch (Exception e) {
            log.error("从流程JSON提取变量失败", e);
            return variables;
        }
    }

    /**
     * 递归遍历流程节点，提取变量
     */
    private void extractVariablesFromNode(DingTalkProcessNodeDTO node, Set<String> variables) {
        if (node == null) {
            return;
        }

        // 处理当前节点的属性
        if (node.getProperties() != null) {
            extractVariablesFromProperties(node.getProperties(), variables);
        }

        // 处理子节点
        if (node.getChildNode() != null) {
            extractVariablesFromNode(node.getChildNode(), variables);
        }

        // 处理条件节点
        if (!CollectionUtils.isEmpty(node.getConditionNodes())) {
            for (DingTalkProcessNodeDTO conditionNode : node.getConditionNodes()) {
                extractVariablesFromNode(conditionNode, variables);
            }
        }
    }

    /**
     * 从节点属性中提取变量
     */
    @SuppressWarnings("unchecked")
    private void extractVariablesFromProperties(Map<String, Object> properties, Set<String> variables) {
        if (properties == null || properties.isEmpty()) {
            return;
        }

        // 处理条件配置
        Object conditionsObj = properties.get("conditions");
        if (conditionsObj instanceof List) {
            List<List<Map<String, Object>>> conditions = (List<List<Map<String, Object>>>) conditionsObj;
            for (List<Map<String, Object>> conditionGroup : conditions) {
                for (Map<String, Object> condition : conditionGroup) {
                    String paramKey = (String) condition.get("paramKey");
                    if (StringUtils.hasText(paramKey)) {
                        variables.add(paramKey);
                    }
                }
            }
        }

        // 处理其他可能包含变量引用的属性
        extractVariablesFromObject(properties, variables);
    }

    /**
     * 递归从对象中提取变量引用
     */
    @SuppressWarnings("unchecked")
    private void extractVariablesFromObject(Object obj, Set<String> variables) {
        if (obj == null) {
            return;
        }

        if (obj instanceof String) {
            String str = (String) obj;
            // 检查是否包含变量引用模式
            if (str.contains("execution.getVariable(")) {
                Matcher matcher = VARIABLE_PATTERN.matcher(str);
                while (matcher.find()) {
                    String variableName = matcher.group(1);
                    if (StringUtils.hasText(variableName)) {
                        variables.add(variableName);
                    }
                }
            }
        } else if (obj instanceof Map) {
            Map<String, Object> map = (Map<String, Object>) obj;
            for (Object value : map.values()) {
                extractVariablesFromObject(value, variables);
            }
        } else if (obj instanceof List) {
            List<?> list = (List<?>) obj;
            for (Object item : list) {
                extractVariablesFromObject(item, variables);
            }
        }
    }

    /**
     * 根据变量名从主表和子表数据中提取对应的值
     *
     * @param variableName 变量名
     * @param mainTableData 主表数据
     * @param subTableData 子表数据
     * @return 变量值
     */
    public Object extractVariableValue(String variableName, 
                                     Map<String, Object> mainTableData, 
                                     Map<String, List<Map<String, Object>>> subTableData) {
        if (!StringUtils.hasText(variableName)) {
            return null;
        }

        // 1. 首先从主表数据中查找
        if (mainTableData != null && mainTableData.containsKey(variableName)) {
            return mainTableData.get(variableName);
        }

        // 2. 从子表数据中查找
        if (subTableData != null && !subTableData.isEmpty()) {
            for (Map.Entry<String, List<Map<String, Object>>> subTableEntry : subTableData.entrySet()) {
                List<Map<String, Object>> subTableRows = subTableEntry.getValue();
                
                if (!CollectionUtils.isEmpty(subTableRows)) {
                    // 检查子表行数据中是否包含该变量
                    for (Map<String, Object> row : subTableRows) {
                        if (row.containsKey(variableName)) {
                            // 对于子表数据，返回整个子表数据列表
                            return subTableRows;
                        }
                    }
                }
            }
        }

        log.debug("未找到变量{}对应的值", variableName);
        return null;
    }

    /**
     * 构建流程变量Map
     *
     * @param requiredVariables 必要的变量集合
     * @param mainTableData 主表数据
     * @param subTableData 子表数据
     * @return 流程变量Map
     */
    public Map<String, Object> buildProcessVariables(Set<String> requiredVariables,
                                                    Map<String, Object> mainTableData,
                                                    Map<String, List<Map<String, Object>>> subTableData) {
        Map<String, Object> variables = new HashMap<>();
        
        if (CollectionUtils.isEmpty(requiredVariables)) {
            log.debug("没有必要的变量需要设置");
            return variables;
        }

        for (String variableName : requiredVariables) {
            Object value = extractVariableValue(variableName, mainTableData, subTableData);
            if (value != null) {
                variables.put(variableName, value);
                log.debug("设置流程变量: {} = {}", variableName, value);
            } else {
                log.warn("变量{}在数据中未找到对应值，将设置为null", variableName);
                variables.put(variableName, null);
            }
        }

        log.info("构建流程变量完成，共设置{}个变量", variables.size());
        return variables;
    }
}
