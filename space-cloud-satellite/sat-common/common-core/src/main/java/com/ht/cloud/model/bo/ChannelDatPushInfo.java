package com.ht.cloud.model.bo;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;


@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChannelDatPushInfo implements Serializable {

    /**
     *
     */
    private static final long serialVersionUID = 1L;

    /**
     * 推送列表
     */
    private List<String> pushPathList = new ArrayList<>();

    /**
     * 卫星名称
     */
    private String satelliteName;

    /**
     * 时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime time;

    /**
     * 卫星ID
     */
    Long satelliteId;

    /**
     * 任务ID
     */
    Long taskId;

    public ChannelDatPushInfo(List<String> pushPathList, String satelliteName, LocalDateTime time, Long satelliteId) {
        this.pushPathList = pushPathList;
        this.satelliteName = satelliteName;
        this.time = time;
        this.satelliteId = satelliteId;
    }
}
