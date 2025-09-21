package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.enums.MeetingStatusEnum;
import com.ht.cloud.model.dto.meeting.QueryAppointDateMeetingDTO;
import com.ht.cloud.model.dto.meeting.SaveMeetingDTO;
import com.ht.cloud.model.entity.BMeeting;
import com.ht.cloud.model.entity.SMeetingDeviceConfig;
import com.ht.cloud.model.vo.meeting.MeetingVo;
import com.ht.cloud.service.IBMeetingService;
import com.ht.cloud.service.IBProcessService;
import com.ht.cloud.service.IBProcessTemplateService;
import com.ht.cloud.service.IRProcessNodeService;
import com.ht.cloud.service.ISMeetingDeviceConfigService;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.ht.cloud.utils.ServiceUtil;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 会议公共查询控制器
 *
 * @author Claude
 */
@Slf4j
@RestController
@SatPermission(apiDesc = "会议公共查询", satellite = false)
@RequestMapping("/meetingCommon")
public class MeetingCommonController {


    @Autowired
    private ISMeetingDeviceConfigService meetingDeviceConfigService;

    /**
     * 查询设备列表
     * @return
     */
    @SatPermission(apiDesc = "查询设备列表", satellite = false)
    @GetMapping("/listMeetingDeviceConfig")
    public CommonResponse<List<SMeetingDeviceConfig>> listMeetingDeviceConfig() {
        List<SMeetingDeviceConfig> meetingDeviceConfigList = meetingDeviceConfigService.lambdaQuery().select().list();
        return CommonResponse.success(meetingDeviceConfigList);
    }


}