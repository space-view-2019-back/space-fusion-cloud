package com.ht.cloud.model.vo.screen;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class TelemetryInfoVo {

    /**
     * 主键-int8雪花算法
     */
    private Long id;

    /**
     * 遥测接收站点ID
     */
    @JsonIgnore
    private Long receiveStationId;

    /**
     * 地面站接收信息
     */
    private String stationInfo;

    /**
     * 是否有异常警告
     */
    private boolean hasError = false;

    private Long satelliteId;

    /**
     * 卫星名称
     */
    private String satelliteName;

    /**
     * 值班人员b_user_id表id
     */
    @JsonIgnore
    private Long caretakerUserId;

    /**
     * 值班人员信息
     */
    private UserBasicInfoVo caretakerUser;

    /**
     * 过境时间间隔（分钟）
     */
    private Long betweenMinutes;

    /**
     * 计划开始时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime scheduledStartTime;

    /**
     * 计划结束时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime scheduledEndTime;

    /**
     * 实际开始时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime actualStartTime;

    /**
     * 实际结束时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime actualEndTime;

}
