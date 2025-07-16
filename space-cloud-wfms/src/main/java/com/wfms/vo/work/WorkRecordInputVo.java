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
public class WorkRecordInputVo {

    @ApiModelProperty(value = "分组名称")
    private String groupName;

    @ApiModelProperty(value = "是否属于型号")
    private boolean model;

    @ApiModelProperty(value = "填报详情")
    private List<WorkRecordInputDetailVo> detailList;

    public WorkRecordInputVo(String groupName) {
        this.groupName = groupName;
        detailList = new ArrayList<>();
    }
}
