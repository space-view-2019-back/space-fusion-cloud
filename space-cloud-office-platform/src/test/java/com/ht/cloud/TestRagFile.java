package com.ht.cloud;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.IdUtil;
import com.ht.cloud.enums.RagPullFileProgressStatusEnum;
import com.ht.cloud.forest.ragflow.client.ChatAssistantManagementClient;
import com.ht.cloud.forest.ragflow.model.ChatAssistantManagementRequest;
import com.ht.cloud.forest.ragflow.model.ChatAssistantManagementResponse;
import com.ht.cloud.forest.ragflow.model.DocumentManagementResponse;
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

import java.math.BigDecimal;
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


    /**
     * 拉取本地没有的progress和fileSize
     */
    @Test
    public void testUpdateNoData(){
        // 查询本地文件记录，progress为null或者fileSize为null的
        List<BRagDatasetFile> ragDatasetFileList = ragDatasetFileService.lambdaQuery()
                .isNull(BRagDatasetFile::getProgress)
                .or()
                .isNull(BRagDatasetFile::getFileSize)
                .list();
        if(CollectionUtil.isNotEmpty(ragDatasetFileList)){
            ragDatasetFileList.forEach(ragDatasetFile -> {
                Map<String, Object> queryParams =  new HashMap<>();
                queryParams.put("id", ragDatasetFile.getFileOutId());
                CommonResponse<DocumentManagementResponse.ListDocumentsResponseData> listDocumentsResponseDataCommonResponse = ragDatasetFileService.listDocuments(ragDatasetFile.getDatasetOutId(), queryParams);
                if(listDocumentsResponseDataCommonResponse.isStatus()){
                    DocumentManagementResponse.ListDocumentsResponseData listDocumentsResponseData = listDocumentsResponseDataCommonResponse.getInfo();
                    List<DocumentManagementResponse.ListDocumentsResponseData.DocumentInfo> docs = listDocumentsResponseData.getDocs();
                    if(CollectionUtil.isNotEmpty(docs)){
                        DocumentManagementResponse.ListDocumentsResponseData.DocumentInfo documentInfo = docs.get(0);
                        ragDatasetFile.setProgress(new BigDecimal(documentInfo.getProgress()));
                        ragDatasetFile.setFileSize(documentInfo.getSize());
                        ragDatasetFileService.lambdaUpdate().eq(BRagDatasetFile::getId, ragDatasetFile.getId())
                                .set(BRagDatasetFile::getProgress, ragDatasetFile.getProgress())
                                .set(BRagDatasetFile::getFileSize, ragDatasetFile.getFileSize())
                                .update();
                    }
                }
            });

        }
    }


    /**
     * 手动拉取progress同步
     */
    @Test
    public void testPullProgress(){
        // 查询本地文件记录，progress为null或者小于1的数据
        List<BRagDatasetFile> ragDatasetFileList = ragDatasetFileService.lambdaQuery()
                .isNull(BRagDatasetFile::getProgress)
                .or()
                .lt(BRagDatasetFile::getProgress, new BigDecimal(1))
                .or()
                .eq(BRagDatasetFile::getPullProgressStatus,  RagPullFileProgressStatusEnum.PULLING)
                .list();
        if(CollectionUtil.isNotEmpty(ragDatasetFileList)){
            ragDatasetFileList.forEach(ragDatasetFile -> {
                Map<String, Object> queryParams =  new HashMap<>();
                queryParams.put("id", ragDatasetFile.getFileOutId());
                CommonResponse<DocumentManagementResponse.ListDocumentsResponseData> listDocumentsResponseDataCommonResponse = ragDatasetFileService.listDocuments(ragDatasetFile.getDatasetOutId(), queryParams);
                if(listDocumentsResponseDataCommonResponse.isStatus()){
                    DocumentManagementResponse.ListDocumentsResponseData listDocumentsResponseData = listDocumentsResponseDataCommonResponse.getInfo();
                    List<DocumentManagementResponse.ListDocumentsResponseData.DocumentInfo> docs = listDocumentsResponseData.getDocs();
                    if(CollectionUtil.isNotEmpty(docs)){
                        DocumentManagementResponse.ListDocumentsResponseData.DocumentInfo documentInfo = docs.get(0);
                        ragDatasetFile.setProgress(new BigDecimal(documentInfo.getProgress()));
                        RagPullFileProgressStatusEnum ragPullFileProgressStatusEnum = null;
                        if(ragDatasetFile.getProgress().compareTo(BigDecimal.ONE) == 0){
                            ragPullFileProgressStatusEnum = RagPullFileProgressStatusEnum.PULL_COMPLETE;
                        } else if (ragDatasetFile.getProgress().compareTo(BigDecimal.ONE) < 0 && ragDatasetFile.getProgress().compareTo(BigDecimal.ZERO) >= 0){
                            ragPullFileProgressStatusEnum = RagPullFileProgressStatusEnum.PULLING;
                        } else if (ragDatasetFile.getProgress().compareTo(BigDecimal.ZERO) < 0){
                            ragPullFileProgressStatusEnum = RagPullFileProgressStatusEnum.PULL_FAILED;
                        } else {
                            ragPullFileProgressStatusEnum = RagPullFileProgressStatusEnum.STOP_PARSE;
                        }
                        ragDatasetFileService.lambdaUpdate().eq(BRagDatasetFile::getId, ragDatasetFile.getId())
                                .set(BRagDatasetFile::getProgress, ragDatasetFile.getProgress())
                                .set(BRagDatasetFile::getPullProgressStatus, ragPullFileProgressStatusEnum)
                                .update();
                    }
                } else {
                    log.error(ragDatasetFile.getFileOutId()+"，拉取进度失败：{}", listDocumentsResponseDataCommonResponse.getMsg());
                }
                // 睡眠
                try {
                    Thread.sleep(200);
                } catch (InterruptedException e){
                    log.error("线程休眠异常", e);
                }
            });

        }
    }

    /**
     * 手动拉取progress异步
     */
    @Test
    public void testPullProgressAsync(){
        // 查询本地文件记录，progress为null或者fileSize为null的
        List<BRagDatasetFile> ragDatasetFileList = ragDatasetFileService.lambdaQuery()
                .eq(BRagDatasetFile::getFileOutId, "abd33232403511f0893912cccde9a668")
                .list();
        if(CollectionUtil.isNotEmpty(ragDatasetFileList)){
            ragDatasetFileList.forEach(ragDatasetFile -> {
                long pullVersion = IdUtil.getSnowflakeNextId();
                ragDatasetFile.setPullVersion(pullVersion);
                ragDatasetFileService.lambdaUpdate().eq(BRagDatasetFile::getFileOutId, ragDatasetFile.getFileOutId())
                        .set(BRagDatasetFile::getPullProgressStatus, RagPullFileProgressStatusEnum.PULLING.getStatus())
                        .set(BRagDatasetFile::getProgress, BigDecimal.ZERO)
                        .set(BRagDatasetFile::getPullVersion, pullVersion)
                        .update();
                ragDatasetFileService.pollFileStatus(ragDatasetFile.getDatasetOutId(), ragDatasetFile.getFileOutId(), ragDatasetFile.getPullVersion());
            });
        }
        while(true){

        }
    }

}
