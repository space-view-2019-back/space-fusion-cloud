package com.ht.cloud.controller;

import com.ht.cloud.constant.SatSystemGlobalConstant;
import com.ht.cloud.model.dto.QuerySatellitesDTO;
import com.ht.cloud.model.entity.SDingTalkLog;
import com.ht.cloud.model.enums.DingTalkLogEnum;
import com.ht.cloud.service.ISDingTalkLogService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.MarkdownUtil;
import cn.hutool.core.collection.CollectionUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Comparator;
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
    @Operation(summary = "获取钉钉消息发送列表", description = "查询指定卫星近三天的钉钉消息发送记录")
    @PostMapping(value = "/messageList")
    @SatPermission(satellite = true, apiDesc = "获取钉钉消息发送列表")
    public CommonResponse<List<SDingTalkLog>> messageList(@RequestBody @Valid QuerySatellitesDTO satelliteDTO) {
        LocalDateTime endTime = LocalDateTime.now(), startTime = endTime.minusDays(3);
        log.info("日期查询 {}#{}",startTime,endTime);
        List<SDingTalkLog> dingTalkLogs = dingTalkLogService.lambdaQuery()
                .select(SDingTalkLog::getContent,SDingTalkLog::getInsertTime)
                .between(SDingTalkLog::getInsertTime, startTime, endTime)
                .in(SDingTalkLog::getSatelliteId, satelliteDTO.getSatelliteIds())
                .in(SDingTalkLog::getType, List.of(DingTalkLogEnum.EXIT_ENTRY, DingTalkLogEnum.PARAM_ERROR))
                .orderByDesc(SDingTalkLog::getInsertTime)
                .last(SatSystemGlobalConstant.LAST_50)
                .list();
        if(CollectionUtil.isNotEmpty(dingTalkLogs)){
            dingTalkLogs.sort(Comparator.comparing(SDingTalkLog::getInsertTime));
            dingTalkLogs.forEach(item->{
                item.setContent(item.getContent().replaceAll( MarkdownUtil.LINE_BREAK,"\n"));
                item.setInsertTime(null);
            });
        }
        return CommonResponse.success(dingTalkLogs);
    }

}