package com.wfms.vo.work;

import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class WorkRecordInputModelDetailVo {

    @ApiModelProperty(value = "填报主名称")
    private String mainName;

    @ApiModelProperty(value = "填报副名称")
    private String subName;

    @ApiModelProperty(value = "填报详情")
    private List<WorkRecordInputDetailVo> detailList;

    public WorkRecordInputModelDetailVo(String mainName) {
        this.mainName = mainName;
        this.detailList = new ArrayList<>();
    }
}
