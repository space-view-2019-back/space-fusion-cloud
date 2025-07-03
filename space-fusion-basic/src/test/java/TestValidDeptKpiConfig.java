import cn.hutool.core.util.StrUtil;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.sf.basic.SpaceFusionBasicApplication;
import com.sf.basic.model.entity.BDept;
import com.sf.basic.model.entity.SUser;
import com.sf.basic.service.IBDeptService;
import com.sf.basic.service.feign.SpaceFusionOfficePlatformFeignService;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.dto.rag.AddNewRagAssistantDTO;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Slf4j
@SpringBootTest(classes = SpaceFusionBasicApplication.class)
public class TestValidDeptKpiConfig {

    @Autowired
    private IBDeptService deptService;




  /*  @Test
    public void test() throws Exception {
        // 1. 定义ObjectMapper
        com.fasterxml.jackson.databind.ObjectMapper objectMapper = new com.fasterxml.jackson.databind.ObjectMapper();
        objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false); // 移动到此处
        // 2. 读取文件
        java.io.File file = new java.io.File("D:/zuzhijiagou/department.json");
        // 3. 反序列化为List<DepartmentNodeDTO>
        java.util.List<DepartmentNodeDTO> rootList = objectMapper.readValue(
                file,
                objectMapper.getTypeFactory().constructCollectionType(java.util.List.class, DepartmentNodeDTO.class)
        );

        // 4. 拍平所有节点
        java.util.List<DepartmentNodeDTO> flatList = new java.util.ArrayList<>();
        for (DepartmentNodeDTO node : rootList) {
            flatten(node, flatList);
        }
        // 5. 打印所有节点
        *//*for (DepartmentNodeDTO node : flatList) {
            System.out.println(node.getNodeId() + ": " + node.getText());
        }*//*
        // 转换成text nodeid map
        java.util.Map<String, String> textNodeIdMap = flatList.stream().collect(Collectors.toMap(DepartmentNodeDTO::getText, DepartmentNodeDTO::getNodeId));
        List<BDept> list = deptService.lambdaQuery().list();
        for (BDept dept : list) {
            if (dept.getText() != null) {
                String nodeId = textNodeIdMap.get(dept.getText());
                if(StrUtil.isBlank(nodeId)){
                    log.error("未找到节点：{}", dept.getText());
                }else {
                    if(!dept.getNodeId().equals(Integer.parseInt(nodeId))){
                        log.error("节点ID不一致：{}", dept.getText());
                    }
                }
            }
        }
    }

    // 递归拍平
    private void flatten(DepartmentNodeDTO node, java.util.List<DepartmentNodeDTO> flatList) {
        flatList.add(node);
        if (node.getChildren() != null) {
            for (DepartmentNodeDTO child : node.getChildren()) {
                flatten(child, flatList);
            }
        }
    }

    // 内部DTO类
    public static class DepartmentNodeDTO {
        private String nodeId;
        private String text;
        private java.util.List<DepartmentNodeDTO> children;
        public String getNodeId() { return nodeId; }
        public void setNodeId(String nodeId) { this.nodeId = nodeId; }
        public String getText() { return text; }
        public void setText(String text) { this.text = text; }
        public java.util.List<DepartmentNodeDTO> getChildren() { return children; }
        public void setChildren(java.util.List<DepartmentNodeDTO> children) { this.children = children; }
    }*/

}
