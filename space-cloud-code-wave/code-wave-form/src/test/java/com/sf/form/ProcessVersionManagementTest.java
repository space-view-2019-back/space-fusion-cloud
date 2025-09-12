package com.sf.form;

import com.sf.form.model.dto.ProcessDefinitionCreateDTO;
import com.sf.form.model.dto.ProcessVersionCreateDTO;
import com.sf.form.model.dto.DingTalkProcessNodeDTO;
import com.sf.form.model.enums.DingTalkNodeTypeEnum;
import com.sf.form.model.enums.ProcessBusTypeEnum;
import com.sf.form.service.IBProcessDefinitionService;
import com.sf.form.service.IBProcessVersionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.HashMap;

/**
 * 流程版本管理系统测试
 *
 * @author system
 * @since 2025-01-15
 */
@SpringBootTest
@ActiveProfiles("test")
public class ProcessVersionManagementTest {

    @Autowired
    private IBProcessDefinitionService processDefinitionService;

    @Autowired
    private IBProcessVersionService processVersionService;

    @Test
    public void testCreateProcessDefinition() {
        // 创建流程定义
        ProcessDefinitionCreateDTO createDTO = new ProcessDefinitionCreateDTO();
        createDTO.setBusId(12345L);
        createDTO.setBusType(ProcessBusTypeEnum.LOW_CODE_BUSINESS);
        createDTO.setProcessName("测试流程");
        createDTO.setDescription("这是一个测试流程");

        Long processDefinitionId = processDefinitionService.createProcessDefinition(createDTO);
        System.out.println("创建的流程定义ID: " + processDefinitionId);
    }

    @Test
    public void testCreateProcessVersion() {
        // 先创建流程定义
        ProcessDefinitionCreateDTO createDTO = new ProcessDefinitionCreateDTO();
        createDTO.setBusId(12346L);
        createDTO.setBusType(ProcessBusTypeEnum.LOW_CODE_BUSINESS);
        createDTO.setProcessName("测试流程2");
        createDTO.setDescription("这是一个测试流程2");

        Long processDefinitionId = processDefinitionService.createProcessDefinition(createDTO);
        System.out.println("创建的流程定义ID: " + processDefinitionId);

        // 创建流程版本
        ProcessVersionCreateDTO versionDTO = new ProcessVersionCreateDTO();
        versionDTO.setProcessDefinitionId(processDefinitionId);
        versionDTO.setPublished(false); // 保存为草稿

        // 创建简单的钉钉流程节点
        DingTalkProcessNodeDTO processNode = new DingTalkProcessNodeDTO();
        processNode.setType(DingTalkNodeTypeEnum.START);
        processNode.setName("开始节点");
        processNode.setNodeId("start_1");
        processNode.setProperties(new HashMap<>());

        versionDTO.setProcessJson(processNode);

        Long versionId = processVersionService.createProcessVersion(versionDTO);
        System.out.println("创建的流程版本ID: " + versionId);
    }
}
