package com.ht.cloud.model.dto.data;

import cn.hutool.core.date.DatePattern;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.ht.cloud.model.entity.BAisHistory;
import com.ht.cloud.model.enums.AisPushChannelEnum;
import com.ht.cloud.model.enums.AisPushStatusEnum;
import com.ht.cloud.model.enums.AisSourceEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;
import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
public class QueryAisHistoryDto extends Page<BAisHistory> {

    /**
     * 卫星ID
     */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private List<Long> satelliteIds;

    /**
     * 文件名
     */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String fileName;

    /**
     * 数据来源：	1：23所	2：TM数传	3：DFH文件扫描	4：数据补录
     */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private AisSourceEnum sourceType;

    /**
     * 推送类型： 1，船讯网 2，瓯海星
     */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private AisPushChannelEnum pushChannel;


    /**
     * 推送状态
     * WAIT(0, "等待推送"),
     * HANDLE(1, "推送中"),
     * SUCCESS(2, "推送成功"),
     * FAIL(3, "推送失败");
     */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private AisPushStatusEnum pushStatus;

    /**
     * 查询时间段-开始
     */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    @NotNull
    private LocalDateTime startTime;

    /**
     * 查询时间段-结束
     */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    @NotNull
    private LocalDateTime endTime;

}
