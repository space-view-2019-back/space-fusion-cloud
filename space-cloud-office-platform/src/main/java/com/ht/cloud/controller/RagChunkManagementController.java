package com.ht.cloud.controller;

import com.ht.cloud.forest.ragflow.client.ChunkManagementWithinDatasetClient;
import com.ht.cloud.forest.ragflow.model.ChunkRetrievalRequest;
import com.ht.cloud.forest.ragflow.model.ChunkRetrievalResponse;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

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
            // 调用API
            ChunkRetrievalResponse response = chunkManagementWithinDatasetClient.retrieveChunks(request);
            
            if (response.isSuccess()) {
                return CommonResponse.success(response.getData(ChunkRetrievalResponse.RetrievalResponseData.class));
            } else {
                return CommonResponse.error(response.getMessage());
            }
        } catch (Exception e) {
            log.error("检索数据块失败", e);
            return CommonResponse.error("检索数据块失败：" + e.getMessage());
        }
    }
} 