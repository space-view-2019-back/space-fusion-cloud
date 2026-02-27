package com.wfms.dto.node;

import cn.hutool.core.date.DatePattern;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.wfms.dto.PageDTO;
import com.wfms.entity.BProcessNode;
import com.wfms.enums.ProcessNodeStatusEnum;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class QueryNodePageDTO extends Page<BProcessNode> {

    @ApiModelProperty(value = "型号ID")
    private Long styleId;

    @ApiModelProperty(value = "开始时间（yyyy-MM-dd HH:mm:ss）")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime startTime;

    @ApiModelProperty(value = "结束时间（yyyy-MM-dd HH:mm:ss）")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime endTime;

    @ApiModelProperty(value = "节点名称")
    private String name;

    /**
     * 节点状态
     */
    @ApiModelProperty(value = "节点状态")
    private ProcessNodeStatusEnum nodeStatus;

    /**
     * 是否待审批
     */
    private boolean apply;

    /**
     * 是否审批过的
     */
    private boolean complete;

    private Long userId;

}
