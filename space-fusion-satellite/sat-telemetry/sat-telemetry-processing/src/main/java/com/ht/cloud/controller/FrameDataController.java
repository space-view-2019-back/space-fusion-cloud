package com.ht.cloud.controller;

import com.ht.cloud.factory.TelemetryFrameFactory;
import com.ht.cloud.model.bo.TelemetryFrameDataMessage;
import com.ht.cloud.model.enums.TimeTypeEnum;
import com.ht.cloud.model.vo.TelemetryParseConfig;
import com.ht.cloud.service.IBFrameDataService;
import com.ht.cloud.service.ITDBFrameDataService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.DateUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 遥测帧数据接口
 */
@Slf4j
@RestController
@RequestMapping("/frameData")
@SatPermission(apiDesc = "遥测帧数据接口", satellite = true)
public class FrameDataController {

    @Autowired
    IBFrameDataService frameDataService;

    @Autowired
    ITDBFrameDataService tdFrameDataService;

    @Autowired
    IRedisService redisService;

    /**
     * 解包帧数据
     */
    @SatPermission(apiDesc = "解包帧数据", satellite = true)
    @PostMapping("/unpackFrameData")
    public void unpackFrameData(Long satelliteId, LocalDateTime startTime, LocalDateTime endTime) {
        List<LocalDateTime[]> splits = DateUtil.splitByDay(startTime, endTime, 7);
        splits.forEach(split -> {
            tdFrameDataService.query(satelliteId, null, TimeTypeEnum.SATELLITE_TIME, true, split[0], split[1])
                    .forEach(frameData -> {
                        TelemetryFrameDataMessage message = new TelemetryFrameDataMessage(
                                satelliteId, frameData.getData(),
                                new TelemetryParseConfig(frameData.getTaskId(), frameData.getInsertTime(), TelemetryParseConfig.DataTypeEnum.ONLY_UNPACK_PACKAGE, false));
                        TelemetryFrameFactory.makeTelemetryFrame(message);
                    });
        });
    }


}
