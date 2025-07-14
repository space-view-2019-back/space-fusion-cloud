package com.wfms.dto.work;

import cn.hutool.core.util.ObjectUtil;
import com.wfms.constant.SystemGlobalConstant;
import com.wfms.entity.BWorkType;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class WorkTypeDTO {

    @ApiModelProperty(value = "ID（传值为修改）")
    private Long id;

    @ApiModelProperty(value = "父节点")
    private Long parentId;

    /**
     * 名称
     */
    @ApiModelProperty(value = "名称(2-20)")
    @NotBlank(message = "名称")
    @Size(min = 2, max = 20)
    private String name;

    public BWorkType transEty() {
        parentId = ObjectUtil.isNull(parentId) ? SystemGlobalConstant.DEF_PARENT_ID : parentId;
        return new BWorkType(id, parentId, name);
    }

}
