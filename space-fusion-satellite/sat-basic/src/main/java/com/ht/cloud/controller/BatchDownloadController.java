package com.ht.cloud.controller;

import com.ht.cloud.model.dto.batchDownload.BatchDownloadPathDTO;
import com.ht.cloud.model.entity.DCustomDict;
import com.ht.cloud.service.IDCustomDictService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.ApiTypeEnum;
import com.sf.core.utils.JacksonUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 批量下载控制器
 */
@Slf4j
@Tag(name = "batchDownloadController", description = "批量下载控制器")
@RestController
@SatPermission(satellite = true, apiDesc = "批量下载控制器")
@RequestMapping("batchDownload")
public class BatchDownloadController {

    @Autowired
    private IDCustomDictService customDictService;

    /**
     * 获取下载路径列表
     */
    @Operation(summary = "获取下载路径列表", description = "获取批量下载路径配置列表")
    @PostMapping("/getBatchDownloadPathList")
    @SatPermission(satellite = false, apiDesc = "获取下载路径列表", type = ApiTypeEnum.PUBLIC_API)
    public CommonResponse<List<BatchDownloadPathDTO>> getBatchDownloadPathList() {
        String batchDownloadListPathList = customDictService.getValue("ALL_BATCH_DOWNLOAD_PATH_LIST");
        return CommonResponse.success(JacksonUtil.jsonToList(batchDownloadListPathList, BatchDownloadPathDTO.class));
    }
}
