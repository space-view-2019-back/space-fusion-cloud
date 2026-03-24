package com.wfms.dto.process;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.wfms.enums.HolidayType;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class ProcessInfoDataDTO {

    /**
     * 主键-int8雪花算法
     */
    private Long id;

    /**
     * 型号
     */
    @NotNull(message = "型号ID")
    private Long styleId;

    /**
     * 专业组
     */
    @NotBlank(message = "专业组")
    private String techGroup;

    @ApiModelProperty("所属分系统")
    @NotBlank
    private String systemGroup;

    /**
     * 流程名称
     */
    @NotBlank(message = "流程名称")
    private String name;

    /**
     * 开始时间
     */
    @NotNull(message = "开始时间")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime startTime;


    @NotNull(message = "开始时间")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime endTime;

    /**
     * 默认审核人
     */
    @NotNull(message = "默认审核人")
    private Long defApplyUserId;

    /**
     * 图例描述1
     */
    private String starDesc;


    /**
     * 图例描述2
     */
    private String squareDesc;


    /**
     * 图例描述3
     */
    private String triangleDesc;

    /**
     * 关联使用的节点ID
     */
    private Long joinUseNodeId;

    @NotNull(message = "节假日包含类型")
    private List<HolidayType> holidayCfg;

    /**
     * 抄送人id List
     */
    private List<Long> copySendUserIdList;

}
