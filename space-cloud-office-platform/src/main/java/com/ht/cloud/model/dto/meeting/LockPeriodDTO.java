package com.ht.cloud.model.dto.meeting;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.sf.core.model.bo.CommonResponse;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 会议室时间段锁定DTO
 * 自动查询当前用户作为审批人的所有会议室并锁定
 */
@Data
@NoArgsConstructor
public class LockPeriodDTO {

    /**
     * 锁定开始时间
     */
    @NotNull(message = "锁定开始时间不能为空")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime lockStartTime;

    /**
     * 锁定结束时间
     */
    @NotNull(message = "锁定结束时间不能为空")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime lockEndTime;

    /**
     * 锁定原因
     */
    @Size(max = 200, message = "锁定原因长度不能超过200字")
    private String lockReason;

    /**
     * 钉钉通知标题
     */
    @Size(max = 100, message = "发送标题长度不能超过100字")
    private String title;

    /**
     * 钉钉通知内容
     */
    @Size(max = 300, message = "发送内容长度不能超过300字")
    private String content;

    public CommonResponse<?> validate() {
        if (lockStartTime.isAfter(lockEndTime) || lockStartTime.isEqual(lockEndTime)) {
            return CommonResponse.validateFailed("锁定开始时间必须早于结束时间！");
        }
        return CommonResponse.success();
    }
}