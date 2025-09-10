package com.sf.process.utils;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sf.process.model.dto.DingTalkProcessNodeDTO;
import com.sf.process.model.dto.ProcessConvertRequestDTO;
import com.sf.process.model.enums.ProcessBusTypeEnum;
import com.sf.process.model.vo.ProcessConvertResponseVO;
import com.sf.process.service.IBProcessConfigService;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 表单控件条件转换测试
 *
 * @author system
 * @since 2025-01-15
 */
@Slf4j
@SpringBootTest
@ActiveProfiles("test")
public class FormControlConditionTest {

    @Autowired
    private IBProcessConfigService processConfigService;

    @Autowired
    private FormControlConditionConverter formControlConverter;

    @Autowired
    private ObjectMapper objectMapper;

    /**
     * 测试单选框控件条件转换
     */
    @Test
    public void testSelectFieldCondition() throws Exception {
        // 构建单选框条件
        Map<String, Object> condition = formControlConverter.convertFormControlToCondition(
            "DDSelectField_1QQ4705DOQ9S0",
            "DDSelectField", 
            "单选框",
            List.of("选项1", "选项2", "选项4")
        );

        // 验证条件结构
        assertEquals("dingtalk_actioner_value_condition", condition.get("type"));
        assertEquals("DDSelectField_1QQ4705DOQ9S0", condition.get("paramKey"));
        assertEquals("单选框", condition.get("paramLabel"));
        assertEquals(List.of("选项1", "选项2", "选项4"), condition.get("paramValues"));
        assertFalse((Boolean) condition.get("isEmpty"));

        log.info("单选框条件转换结果: {}", condition);
    }

    /**
     * 测试用户选择控件条件转换
     */
    @Test
    public void testUserFieldCondition() throws Exception {
        Map<String, Object> condition = formControlConverter.convertFormControlToCondition(
            "UserField_USER001",
            "UserField",
            "人员选择",
            "012366631420944375"
        );

        assertEquals("dingtalk_actioner_dept_condition", condition.get("type"));
        assertEquals("UserField_USER001", condition.get("paramKey"));
        assertEquals("人员选择", condition.get("paramLabel"));
        
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> conds = (List<Map<String, Object>>) condition.get("conds");
        assertEquals(1, conds.size());
        assertEquals("user", conds.get(0).get("type"));
        assertEquals("012366631420944375", conds.get(0).get("value"));

        log.info("用户选择条件转换结果: {}", condition);
    }

    /**
     * 测试部门选择控件条件转换
     */
    @Test
    public void testDepartmentFieldCondition() throws Exception {
        Map<String, Object> condition = formControlConverter.convertFormControlToCondition(
            "DepartmentField_DEPT001",
            "DepartmentField",
            "部门选择", 
            "439437043"
        );

        assertEquals("dingtalk_actioner_dept_component_condition", condition.get("type"));
        assertEquals("DepartmentField_DEPT001", condition.get("paramKey"));
        assertEquals("部门选择", condition.get("paramLabel"));
        
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> conds = (List<Map<String, Object>>) condition.get("conds");
        assertEquals(1, conds.size());
        assertEquals("dept", conds.get(0).get("type"));
        assertEquals("439437043", conds.get(0).get("value"));

        log.info("部门选择条件转换结果: {}", condition);
    }

    /**
     * 测试数字字段条件转换
     */
    @Test
    public void testNumberFieldCondition() throws Exception {
        Map<String, Object> condition = formControlConverter.convertFormControlToCondition(
            "NumberField_NUM001",
            "NumberField",
            "数字字段",
            100
        );

        assertEquals("dingtalk_actioner_value_condition", condition.get("type"));
        assertEquals("NumberField_NUM001", condition.get("paramKey"));
        assertEquals("数字字段", condition.get("paramLabel"));
        assertEquals("100", condition.get("paramValue"));
        assertEquals("number_compare", condition.get("bizAlias"));

        log.info("数字字段条件转换结果: {}", condition);
    }

    /**
     * 测试子表字段条件转换
     */
    @Test
    public void testSubTableFieldCondition() throws Exception {
        Map<String, Object> condition = formControlConverter.convertFormControlToCondition(
            "SubTable_001.field_name",
            "SubTableField",
            "子表字段",
            "子表值"
        );

        assertEquals("dingtalk_actioner_value_condition", condition.get("type"));
        assertEquals("SubTable_001.field_name", condition.get("paramKey"));
        assertEquals("子表字段(子表)", condition.get("paramLabel"));
        assertEquals("子表值", condition.get("paramValue"));
        assertEquals("sub_table", condition.get("bizAlias"));

        log.info("子表字段条件转换结果: {}", condition);
    }

    /**
     * 测试完整的表单控件流程转换
     */
    @Test
    public void testCompleteFormControlProcessConversion() throws Exception {
        // 构建包含多种表单控件条件的流程JSON
        String formControlProcessJson = """
        {
            "type": "start",
            "name": "发起人", 
            "nodeId": "sid-startevent",
            "properties": {},
            "childNode": {
                "type": "route",
                "nodeId": "route_form_001",
                "conditionNodes": [{
                    "name": "表单控件条件",
                    "type": "condition",
                    "nodeId": "form_condition_001",
                    "properties": {
                        "conditions": [[{
                            "type": "dingtalk_actioner_value_condition",
                            "paramKey": "DDSelectField_1QQ4705DOQ9S0",
                            "paramLabel": "单选框",
                            "paramValues": ["选项1", "选项4", "选项5"],
                            "isEmpty": false,
                            "valid": "valid"
                        }, {
                            "type": "dingtalk_actioner_dept_condition",
                            "paramKey": "UserField_USER001",
                            "paramLabel": "人员选择",
                            "conds": [{
                                "type": "user",
                                "value": "012366631420944375",
                                "attrs": {"name": "王欢"}
                            }],
                            "isEmpty": false
                        }, {
                            "type": "dingtalk_actioner_value_condition", 
                            "paramKey": "NumberField_AMOUNT",
                            "paramLabel": "金额",
                            "paramValue": "1000",
                            "isEmpty": false,
                            "valid": "valid",
                            "bizAlias": "number_compare"
                        }]]
                    },
                    "childNode": {
                        "type": "approver",
                        "name": "表单审批人",
                        "nodeId": "form_approver_001",
                        "properties": {
                            "actionerRules": [{
                                "type": "target_originator"
                            }]
                        }
                    }
                }, {
                    "name": "默认条件",
                    "type": "condition",
                    "nodeId": "default_form_condition",
                    "properties": {
                        "conditions": [[]]
                    },
                    "isdefault": true
                }]
            }
        }
        """;

        // 解析并转换
        DingTalkProcessNodeDTO processJson = objectMapper.readValue(formControlProcessJson, DingTalkProcessNodeDTO.class);
        
        ProcessConvertRequestDTO request = new ProcessConvertRequestDTO();
        request.setBusId(3001L);
        request.setBusType(ProcessBusTypeEnum.LOW_CODE_BUSINESS);
        request.setProcessJson(processJson);
        request.setCreateBy(200L);

        ProcessConvertResponseVO response = processConfigService.convertDingTalkToBpmn(request);

        // 验证转换结果
        assertNotNull(response);
        assertTrue(response.getSuccess(), "表单控件流程转换应该成功");
        assertNotNull(response.getBpmnXml());

        String bpmnXml = response.getBpmnXml();
        log.info("表单控件流程转换结果:\n{}", bpmnXml);

        // 验证BPMN XML包含表单控件相关的条件表达式
        assertTrue(bpmnXml.contains("bpmn:conditionExpression"));
        assertTrue(bpmnXml.contains("execution.getVariable"));
        assertTrue(bpmnXml.contains("DDSelectField_1QQ4705DOQ9S0"));
        assertTrue(bpmnXml.contains("NumberField_AMOUNT"));
        assertTrue(bpmnXml.contains("initiator"));

        log.info("表单控件流程转换测试通过！");
    }

    /**
     * 测试批量表单条件转换
     */
    @Test
    public void testBatchFormConditionConversion() {
        // 模拟前端传入的表单条件配置
        List<Map<String, Object>> formConditions = List.of(
            Map.of(
                "controlId", "DDSelectField_STATUS",
                "controlType", "DDSelectField", 
                "controlLabel", "申请状态",
                "conditionValue", List.of("待审批", "审批中")
            ),
            Map.of(
                "controlId", "NumberField_AMOUNT",
                "controlType", "NumberField",
                "controlLabel", "申请金额",
                "conditionValue", 5000
            ),
            Map.of(
                "controlId", "UserField_APPLICANT", 
                "controlType", "UserField",
                "controlLabel", "申请人",
                "conditionValue", "user_123456"
            )
        );

        // 批量转换
        List<List<Map<String, Object>>> conditions = formControlConverter.convertFormConditions(formConditions);

        assertNotNull(conditions);
        assertEquals(1, conditions.size()); // 一个条件组
        assertEquals(3, conditions.get(0).size()); // 三个条件

        // 验证各个条件
        List<Map<String, Object>> conditionGroup = conditions.get(0);
        
        // 单选框条件
        Map<String, Object> selectCondition = conditionGroup.get(0);
        assertEquals("dingtalk_actioner_value_condition", selectCondition.get("type"));
        assertEquals("DDSelectField_STATUS", selectCondition.get("paramKey"));
        
        // 数字条件
        Map<String, Object> numberCondition = conditionGroup.get(1);
        assertEquals("dingtalk_actioner_value_condition", numberCondition.get("type"));
        assertEquals("NumberField_AMOUNT", numberCondition.get("paramKey"));
        assertEquals("number_compare", numberCondition.get("bizAlias"));
        
        // 用户条件
        Map<String, Object> userCondition = conditionGroup.get(2);
        assertEquals("dingtalk_actioner_dept_condition", userCondition.get("type"));
        assertEquals("UserField_APPLICANT", userCondition.get("paramKey"));

        log.info("批量表单条件转换测试通过！转换结果: {}", conditions);
    }
} 