package com.wfms.vo.process;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.wfms.dto.process.ProcessNodeDataDTO;
import com.wfms.enums.HolidayType;
import com.wfms.enums.ProcessNodeStatusEnum;
import com.wfms.util.JacksonUtil;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProcessNodeVo {

    @ApiModelProperty("工作日统计")
    private Integer dayCount = 0;

    @ApiModelProperty("工作日统计")
    private Integer workCount = 0;

    @ApiModelProperty("节假日统计")
    private Integer holidayCount = 0;

    @ApiModelProperty("节假日统计")
    private List<ProcessNodeDataDTO> nodeList = new ArrayList<>();

    public void putData(Integer dayCount, Integer workCount, Integer holidayCount) {
        this.dayCount = dayCount;
        this.workCount = workCount;
        this.holidayCount = holidayCount;
    }

}
