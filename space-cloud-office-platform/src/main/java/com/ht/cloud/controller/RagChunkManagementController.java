package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.forest.ragflow.client.ChunkManagementWithinDatasetClient;
import com.ht.cloud.forest.ragflow.model.ChunkRetrievalRequest;
import com.ht.cloud.forest.ragflow.model.ChunkRetrievalResponse;
import com.ht.cloud.util.QwenTokenizerUtil;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.StrUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

import java.util.List;

/**
 * 知识库数据块管理控制器
 * @author Claude
 */
@Slf4j
@RestController
@SatPermission(apiDesc = "知识库数据块管理控制器", satellite = false)
@RequestMapping("/ragChunk")
public class RagChunkManagementController {

    @Autowired
    private ChunkManagementWithinDatasetClient chunkManagementWithinDatasetClient;

    /**
     * 获取当前登录用户ID
     * @return 用户ID
     */
    private Long getCurrentUserId() {
        return Long.valueOf(SpaceFusionStpUtil.getLoginId().toString());
    }

    /**
     * 检索数据块
     * @param request 检索请求
     * @return 检索结果
     */
    @SatPermission(apiDesc = "检索数据块", satellite = false)
    @PostMapping("/retrieve")
    public CommonResponse<ChunkRetrievalResponse.RetrievalResponseData> retrieveChunks(
            @RequestBody @Valid ChunkRetrievalRequest request) {
        try {

            if(StrUtil.isBlank(request.getQuestion())){
                return CommonResponse.error("请输入有效问题！");
            }

            List<String> tokenizeToWords = QwenTokenizerUtil.tokenizeToWords(request.getQuestion(), "all");
            if(CollectionUtil.isEmpty(tokenizeToWords)){
                return CommonResponse.error("请输入有效的问题，当前分词失败！");
            }

            // 调用API
            ChunkRetrievalResponse response = chunkManagementWithinDatasetClient.retrieveChunks(request);
            
            if (response.isSuccess()) {
                ChunkRetrievalResponse.RetrievalResponseData responseData = response.getData(ChunkRetrievalResponse.RetrievalResponseData.class);
                // 把所有content_ltks和content跟tokenizeToWords中的keyword有关的content进行替换<em>keyword</em>高亮
                for (ChunkRetrievalResponse.ChunkData chunkData : responseData.getChunks()) {
                    for (String keyword : tokenizeToWords) {
                        chunkData.setContent(chunkData.getContent().replaceAll(keyword, "<em>" + keyword + "</em>"));
                        chunkData.setContent_ltks(chunkData.getContent_ltks().replaceAll(keyword, "<em>" + keyword + "</em>"));
                    }
                }
                return CommonResponse.success(responseData);
            } else {
                return CommonResponse.error(response.getMessage());
            }
        } catch (Exception e) {
            log.error("检索数据块失败", e);
            return CommonResponse.error("检索数据块失败：" + e.getMessage());
        }
    }
} 