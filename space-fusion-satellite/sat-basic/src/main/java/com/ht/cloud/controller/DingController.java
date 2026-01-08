package com.ht.cloud.controller;

import com.ht.cloud.constant.SatSystemGlobalConstant;
import com.ht.cloud.model.bo.LoginUserAuthSatellite;
import com.ht.cloud.model.dto.QueryAnySatelliteDTO;
import com.ht.cloud.model.entity.SDingTalkLog;
import com.ht.cloud.service.ISDingTalkLogService;
import com.ht.cloud.utils.SatStpUtil;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;


/**
 * 钉钉接口
 */
@Slf4j
@Tag(name = "dingController", description = "钉钉接口相关的功能，包括钉钉消息发送等功能")
@RestController
@SatPermission(satellite = true, apiDesc = "钉钉接口")
@RequestMapping("/ding")
public class DingController {

    @Autowired
    private ISDingTalkLogService dingTalkLogService;


    /**
     * 获取钉钉消息发送列表
     */
    @PostMapping(value = "/messageList")
    @SatPermission(satellite = true, apiDesc = "获取钉钉消息发送列表")
    public CommonResponse<List<SDingTalkLog>> messageList(@RequestBody @Valid QueryAnySatelliteDTO satelliteDTO) {
        LoginUserAuthSatellite authSatellite = SatStpUtil.authedSatelliteIds(satelliteDTO);
        LocalDateTime endTime = LocalDateTime.now(), startTime = endTime.minusDays(1);
        return CommonResponse.success(dingTalkLogService.lambdaQuery()
                .select(SDingTalkLog::getTitle, SDingTalkLog::getContent)
                .between(SDingTalkLog::getInsertTime, startTime, endTime)
                .in(authSatellite.isCommonUser(), SDingTalkLog::getSatelliteId, authSatellite.getSatelliteIds())
                .orderByDesc(SDingTalkLog::getInsertTime)
                .last(SatSystemGlobalConstant.LAST_50)
                .list());
    }

}