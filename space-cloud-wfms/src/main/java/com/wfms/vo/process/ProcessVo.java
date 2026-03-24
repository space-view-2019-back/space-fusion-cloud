package com.wfms.vo.process;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.wfms.enums.HolidayType;
import com.wfms.enums.ProcessNodeStatusEnum;
import com.wfms.util.JacksonUtil;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProcessVo {

    @ApiModelProperty("ID")
    private Long id;

    @ApiModelProperty("型号")
    private String styleName;

    @ApiModelProperty("型号ID")
    private Long styleId;

    @ApiModelProperty("专业组")
    private String techGroup;

    @ApiModelProperty("所属分系统")
    private String systemGroup;

    @ApiModelProperty("流程名称")
    private String name;

    @ApiModelProperty("状态")
    private ProcessNodeStatusEnum status;

    @ApiModelProperty("默认审核人")
    private Long defApplyUserId;

    @ApiModelProperty("添加人")
    private Long createUserId;

    @ApiModelProperty("添加时间")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime createTime;

    @ApiModelProperty("更新人")
    private Long updateUserId;

    @ApiModelProperty("更新时间")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime updateTime;

    @ApiModelProperty("开始时间")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime startTime;

    @ApiModelProperty("结束时间")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime endTime;

    @ApiModelProperty("五角星描述")
    private String starDesc;

    @ApiModelProperty("矩形描述")
    private String squareDesc;

    @ApiModelProperty("三角形描述")
    private String triangleDesc;

    @ApiModelProperty("关联使用的节点ID")
    private Long joinUseNodeId;

    @ApiModelProperty("节假日计算配置")
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String holidayCfg;

    @ApiModelProperty("节假日计算配置")
    @JsonProperty(value = "holidayCfg")
    private List<HolidayType> holidayCfgList;

    /**
     * 抄送人ids
     */
    private String copySendUserIds;

    /**
     * 抄送人id List
     */
    private List<Long> copySendUserIdList;



    public void initJsonDataToList() {
        holidayCfgList = JacksonUtil.jsonToList(holidayCfg, HolidayType.class);
        copySendUserIdList = JacksonUtil.jsonToList(copySendUserIds, Long.class);
    }

}
