package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.bo.ais.AisExtractResult;
import com.ht.cloud.model.dto.data.QueryAisHistoryDto;
import com.ht.cloud.model.entity.BAisHistory;
import com.ht.cloud.model.entity.RAisPushHistory;
import com.ht.cloud.model.enums.AisPushChannelEnum;
import com.ht.cloud.service.IBAisHistoryService;
import com.ht.cloud.service.IRAisPushHistoryService;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.JacksonUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;


@Slf4j
@RestController
@RequestMapping("/aisHistory")
public class BAisHistoryController {

    @Autowired
    private IBAisHistoryService aisHistoryService;


    @Autowired
    private IRAisPushHistoryService aisPushHistoryService;

    @PostMapping(value = "/listPage")
    public CommonResponse<Page<BAisHistory>> listPage(@RequestBody QueryAisHistoryDto queryDto) {
        if (CollectionUtil.isEmpty(queryDto.getSatelliteIds())) {
            queryDto.setSatelliteIds(null);
        }
        return CommonResponse.success(aisHistoryService.listPage(queryDto));
    }

    @PostMapping(value = "/aisParseDetail")
    public CommonResponse<AisExtractResult> aisParseDetail(@RequestParam(value = "historyId") Long historyId) {
        List<RAisPushHistory> aisPushHistoryList = aisPushHistoryService.lambdaQuery()
                .select(RAisPushHistory::getAisTotalInfo).eq(RAisPushHistory::getHistoryId, historyId).eq(RAisPushHistory::getPushChannel, AisPushChannelEnum.PUSH_DFH).list();
        if (CollectionUtil.isEmpty(aisPushHistoryList)) {
            return CommonResponse.errorMsg("错误historyId：" + historyId);
        }
        return CommonResponse.success(JacksonUtil.parseObject(aisPushHistoryList.getFirst().getAisTotalInfo(), AisExtractResult.class));
    }

    @PostMapping(value = "/getDownloadUrl")
    public CommonResponse<String> getDownloadUrl(@RequestParam(value = "dataId") Long dataId) {
        List<RAisPushHistory> aisPushHistoryList = aisPushHistoryService.lambdaQuery().select(RAisPushHistory::getPushObsPath).eq(RAisPushHistory::getId, dataId).list();
        if (CollectionUtil.isEmpty(aisPushHistoryList)) {
            return CommonResponse.errorMsg("错误dataId：" + dataId);
        }
        return CommonResponse.success("https://qxsj-plat-ais.obs.cn-south-1.myhuaweicloud.com/" + aisPushHistoryList.getFirst().getPushObsPath());
    }

}
