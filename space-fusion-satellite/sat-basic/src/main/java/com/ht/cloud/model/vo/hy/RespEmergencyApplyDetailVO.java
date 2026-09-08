package com.ht.cloud.model.vo.hy;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = false)
@Schema(description = "寰宇应急使用申请明细")
public class RespEmergencyApplyDetailVO {

    /**
     * 全局唯一标识
     */
    @Schema(description = "全局唯一标识")
    private String uuid;

    /**
     * 测控设备UAC对应十进制
     */
    @Schema(description = "测控设备UAC对应十进制")
    private Integer device;

    /**
     * 弧段开始时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "弧段开始时间")
    private LocalDateTime start;

    /**
     * 弧段结束时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "弧段结束时间")
    private LocalDateTime end;

}
