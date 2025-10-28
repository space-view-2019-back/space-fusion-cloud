package com.ht.cloud;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.IdUtil;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ht.cloud.enums.RagPullFileProgressStatusEnum;
import com.ht.cloud.forest.ragflow.client.DocumentManagementClient;
import com.ht.cloud.forest.ragflow.model.DocumentManagementResponse;
import com.ht.cloud.model.entity.BRagDatasetFile;
import com.ht.cloud.service.IBRagDatasetFileService;
import com.sf.core.model.bo.CommonResponse;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@SpringBootTest(classes = OfficialManageApplication.class)
public class TestRagFileNew {

    @Autowired
    private IBRagDatasetFileService  ragDatasetFileService;

    @Autowired
    private DocumentManagementClient documentManagementClient;

    /**
     * 查询rag服务缺失的文件
     */
    @Test
    public void testQueryRagMissingFile(){
        Map<String, Object> params = new HashMap<>();
        params.put("page", 1);
        params.put("page_size", 1000000000);
        DocumentManagementResponse response = documentManagementClient.listDocuments("37db4a04622211f09018aab24d77ea6f", params);
        DocumentManagementResponse.ListDocumentsResponseData responseData = null;
        if (response.getData() != null) {
            if (response.getData() instanceof DocumentManagementResponse.ListDocumentsResponseData) {
                responseData = (DocumentManagementResponse.ListDocumentsResponseData) response.getData();
            } else {
                try {
                    // 尝试将data转换为目标类型（处理可能的反序列化问题）
                    ObjectMapper objectMapper = new ObjectMapper();
                    objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
                    String jsonStr = objectMapper.writeValueAsString(response.getData());
                    responseData = objectMapper.readValue(jsonStr, DocumentManagementResponse.ListDocumentsResponseData.class);

                    List<BRagDatasetFile> ragDatasetFileList = ragDatasetFileService.lambdaQuery().eq(BRagDatasetFile::getDatasetOutId, "37db4a04622211f09018aab24d77ea6f").list();
                    // 查询responseData.docs中不存在的 ragDatasetFileList,DocumentInfo.id对比BRagDatasetFile.fileOutId
                    DocumentManagementResponse.ListDocumentsResponseData responseDataIn = responseData;
                    ragDatasetFileList.removeIf(ragDatasetFile -> {
                        return responseDataIn.getDocs().stream().anyMatch(documentInfo -> documentInfo.getId().equals(ragDatasetFile.getFileOutId()));
                    });
                    // 转换为文件名List
                    List<String> fileNameList = ragDatasetFileList.stream().map(BRagDatasetFile::getFileName).collect(Collectors.toList());
                    log.info("缺失的文件：{}", fileNameList);
                } catch (Exception e) {
                    log.error("转换ListDocumentsResponseData失败", e);
                }
            }
        }

    }



    /**
     * 查询本地缺失的文件
     */
    @Test
    public void testQueryLocalMissingFile(){
        Map<String, Object> params = new HashMap<>();
        params.put("page", 1);
        params.put("page_size", 1000000000);
        DocumentManagementResponse response = documentManagementClient.listDocuments("37db4a04622211f09018aab24d77ea6f", params);
        DocumentManagementResponse.ListDocumentsResponseData responseData = null;
        if (response.getData() != null) {
            if (response.getData() instanceof DocumentManagementResponse.ListDocumentsResponseData) {
                responseData = (DocumentManagementResponse.ListDocumentsResponseData) response.getData();
            } else {
                try {
                    // 尝试将data转换为目标类型（处理可能的反序列化问题）
                    ObjectMapper objectMapper = new ObjectMapper();
                    objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
                    String jsonStr = objectMapper.writeValueAsString(response.getData());
                    responseData = objectMapper.readValue(jsonStr, DocumentManagementResponse.ListDocumentsResponseData.class);

                    List<BRagDatasetFile> ragDatasetFileList = ragDatasetFileService.lambdaQuery().eq(BRagDatasetFile::getDatasetOutId, "37db4a04622211f09018aab24d77ea6f").list();
                    // 查询 ragDatasetFileList 中不存在的 responseData.docs,DocumentInfo.id对比BRagDatasetFile.fileOutId
                    DocumentManagementResponse.ListDocumentsResponseData responseDataIn = responseData;
                    responseDataIn.getDocs().removeIf(documentInfo -> {
                        return ragDatasetFileList.stream().anyMatch(ragDatasetFile -> ragDatasetFile.getFileOutId().equals(documentInfo.getId()));
                    });
                    // 转换为文件名List
                    List<String> fileNameList = responseDataIn.getDocs().stream().map(DocumentManagementResponse.ListDocumentsResponseData.DocumentInfo::getName).collect(Collectors.toList());

                    log.info("本地缺失的文件：{}", fileNameList);
                } catch (Exception e) {
                    log.error("转换ListDocumentsResponseData失败", e);
                }
            }
        }

    }

}
