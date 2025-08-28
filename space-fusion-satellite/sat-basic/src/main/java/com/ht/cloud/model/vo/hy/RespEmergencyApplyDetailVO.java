package com.ht.cloud.model.vo.hy;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = false)
public class RespEmergencyApplyDetailVO {

    /**
     * 全局唯一标识
     */
    private String uuid;

    /**
     * 测控设备UAC对应十进制
     */
    private Integer device;

    /**
     * 弧段开始时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime start;

    /**
     * 弧段结束时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime end;

}
