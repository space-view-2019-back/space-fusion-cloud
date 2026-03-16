package com.wfms.vo.estimateWorkDurationWeight;

import com.baomidou.mybatisplus.annotation.TableField;
import com.wfms.entity.BEstimateWorkDurationWeight;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class EstimateWorkDurationWeightVo extends BEstimateWorkDurationWeight {

    /**
     * 专业组名称（展示用，由 techGroupId 解析得到）
     */
    @TableField(exist = false)
    private String techGroupName;

    /**
     * 型号名称（展示用，由 styleId 解析得到）
     */
    @TableField(exist = false)
    private String workTypeName;
}
