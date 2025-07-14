package com.wfms.dto.work;

import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotEmpty;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class WorkTypeHideDTO {

    @ApiModelProperty(value = "ID列表（传值为修改）")
    @NotEmpty
    private List<Long> idList;

    @ApiModelProperty(value = "是否隐藏(true或者false)")
    private boolean hide;

}
