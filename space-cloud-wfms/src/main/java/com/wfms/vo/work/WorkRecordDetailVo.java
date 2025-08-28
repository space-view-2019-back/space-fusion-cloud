package com.wfms.vo.work;

import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class WorkRecordDetailVo {

    @ApiModelProperty(value = "流程名称")
    private String name;

    @ApiModelProperty(value = "工作时长(含一位小数)")
    private BigDecimal workTime;

}
