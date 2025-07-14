package com.wfms.vo.process;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.wfms.entity.BProcess;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
public class ProcessTimeVo {

    @ApiModelProperty("流程-结束时间")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime processEndTime;

    @ApiModelProperty("流程-更新时间")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime processUpdateTime;

    @ApiModelProperty("节点-更新时间")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime nodeUpdateTime;

    public ProcessTimeVo(LocalDateTime updateTime) {
        this.processUpdateTime = updateTime;
        this.nodeUpdateTime = updateTime;
    }

    public ProcessTimeVo(BProcess process) {
        this.processUpdateTime = process.getUpdateTime();
        this.processEndTime = process.getEndTime();
    }

    public ProcessTimeVo(LocalDateTime updateTime, LocalDateTime processEndTime) {
        this.processUpdateTime = updateTime;
        this.nodeUpdateTime = updateTime;
        this.processEndTime = processEndTime;
    }
}
