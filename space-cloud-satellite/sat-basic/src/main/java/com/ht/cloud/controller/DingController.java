package com.ht.cloud.controller;

import com.ht.cloud.constant.SatSystemGlobalConstant;
import com.ht.cloud.model.bo.LoginUserAuthSatellite;
import com.ht.cloud.model.dto.QueryAnySatelliteDTO;
import com.ht.cloud.model.entity.SDingTalkLog;
import com.ht.cloud.service.ISDingTalkLogService;
import com.ht.cloud.utils.SatStpUtil;
import com.sf.core.model.bo.CommonResponse;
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
@RestController
@RequestMapping("/ding")
public class DingController {

    @Autowired
    private ISDingTalkLogService dingTalkLogService;


    /**
     * 获取钉钉消息发送列表。
     * <p>
     * 根据传入的卫星信息，查询过去一天内发送的钉钉消息记录。返回的消息包括标题和内容，并按发送时间降序排序。
     * </p>
     *
     * @param satelliteDTO 包含卫星ID的请求参数
     * @return 返回包含钉钉消息列表的响应对象
     */

    @PostMapping(value = "/messageList")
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