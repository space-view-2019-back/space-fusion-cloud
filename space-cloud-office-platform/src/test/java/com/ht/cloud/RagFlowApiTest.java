package com.ht.cloud;

import com.ht.cloud.forest.ragflow.client.DatasetManagementClient;
import com.ht.cloud.forest.ragflow.model.DatasetManagementRequest;
import com.ht.cloud.forest.ragflow.model.DatasetManagementResponse;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@Slf4j
@SpringBootTest(classes = OfficialManageApplication.class)
public class RagFlowApiTest {

    @Autowired
    private DatasetManagementClient datasetManagementClient;

    @Test
    public void testCreateDataset() {
        // 构建创建数据集请求
        DatasetManagementRequest.CreateDatasetRequest request = new DatasetManagementRequest.CreateDatasetRequest();
        request.setName("测试数据集-" + System.currentTimeMillis());
        request.setDescription("这是一个用于测试的RagFlow数据集");
        request.setEmbedding_model("BAAI/bge-large-zh-v1.5@BAAI");
        
        // 执行创建数据集API调用
        DatasetManagementResponse response = datasetManagementClient.createDataset(request);
        
        // 验证响应结果
        log.info("创建数据集响应：{}", response);
        Assertions.assertNotNull(response);
        Assertions.assertEquals(0, response.getCode());
        
        // 获取并验证数据集详情
        DatasetManagementResponse.CreateDatasetResponseData data = 
            response.getData(DatasetManagementResponse.CreateDatasetResponseData.class);
        Assertions.assertNotNull(data);
        Assertions.assertNotNull(data.getId());
        Assertions.assertEquals(request.getName(), data.getName());
        Assertions.assertEquals(request.getDescription(), data.getDescription());
        Assertions.assertEquals(request.getEmbedding_model(), data.getEmbedding_model());
    }
}
