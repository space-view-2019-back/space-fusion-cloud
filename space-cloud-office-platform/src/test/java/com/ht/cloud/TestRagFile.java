package com.ht.cloud;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.forest.ragflow.client.ChatAssistantManagementClient;
import com.ht.cloud.forest.ragflow.model.ChatAssistantManagementRequest;
import com.ht.cloud.forest.ragflow.model.ChatAssistantManagementResponse;
import com.ht.cloud.model.entity.BRagDatasetFile;
import com.ht.cloud.service.IBRagDatasetFileService;
import com.ht.cloud.service.IRRagUserChatAssistantService;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@SpringBootTest(classes = OfficialManageApplication.class)
public class TestRagFile {

    @Autowired
    private IBRagDatasetFileService  ragDatasetFileService;


    /**
     * 删除所有知识库的所有文件，不包含文件夹
     */
    @Test
    public void testDeleteAll(){
        List<BRagDatasetFile> ragDatasetFileList = ragDatasetFileService.lambdaQuery().list();
        // 按照数据集ID进行分组
        Map<Long, List<BRagDatasetFile>> ragDatasetFileMap = ragDatasetFileList.stream().collect(Collectors.groupingBy(BRagDatasetFile::getDatasetId));
        // 分批删除
        for (Map.Entry<Long, List<BRagDatasetFile>> entry : ragDatasetFileMap.entrySet()) {
            List<BRagDatasetFile> ragDatasetFiles = entry.getValue();
            List<String> fileOutIds = ragDatasetFiles.stream().map(BRagDatasetFile::getFileOutId).collect(Collectors.toList());
            ragDatasetFileService.deleteDocuments(String.valueOf(entry.getKey()), fileOutIds, 1L);
        }
        // 删除本地记录
        ragDatasetFileService.removeByIds(ragDatasetFileList);
    }

}
