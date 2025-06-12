package com.ht.cloud.init;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.enums.RagPullFileProgressStatusEnum;
import com.ht.cloud.forest.ragflow.model.DocumentManagementResponse;
import com.ht.cloud.model.entity.BRagDatasetFile;
import com.ht.cloud.service.IBRagDatasetFileService;
import com.sf.core.model.bo.CommonResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Slf4j
@Component
public class DataInitRunner implements ApplicationRunner {

    @Autowired
    private IBRagDatasetFileService ragDatasetFileService;

    private static final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    public void run(ApplicationArguments args) throws Exception {
//        executor.submit(() -> {
//            try {
//                initPullProgress();
//            } catch (Exception e) {
//                log.error("初始化文件进度失败", e);
//            } finally {
//                executor.shutdown();
//            }
//        });
    }

    /**
     * 知识库初始化没有进度的文件记录
     */
    public void initPullProgress(){
        // 查询本地文件记录，progress为null或者小于1的数据
        List<BRagDatasetFile> ragDatasetFileList = ragDatasetFileService.getNeedUpdateProgressFileList();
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
                                .set(BRagDatasetFile::getPullVersion,1L)
                                .update();
                    }
                } else {
                    log.error(ragDatasetFile.getFileOutId()+"，拉取进度失败：{}", listDocumentsResponseDataCommonResponse.getMsg());
                }
            });

        } else {
            log.info("没有需要更新进度的文件！！！");
        }
    }
}
