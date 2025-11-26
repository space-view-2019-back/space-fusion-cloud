package com.sf.biz.model.dto.budget;

import cn.hutool.core.util.ObjectUtil;
import com.sf.biz.model.dto.BaseDTO;
import com.sf.biz.model.entity.BBudgetConfig;
import com.sf.biz.model.enums.BudgetConfigTypeEnum;
import com.sf.biz.model.enums.BudgetTypeEnum;
import com.sf.core.utils.MenuUtil;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;


@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class SaveBudgetConfigDTO extends BaseDTO {

    /**
     * 父节点
     */
    private Long parentId;

    /**
     * 名称(2-20)
     */
    @NotBlank(message = "名称")
    @Size(min = 2, max = 20)
    private String name;


    /**
     * 预算类型：0 项目  1部门
     */
    @NotNull
    private BudgetTypeEnum budgetType;

    /**
     * 配置类型 0 常规 1 小计 2 合计 3 可输入
     */
    @NotNull
    private BudgetConfigTypeEnum configType;


    public BBudgetConfig transEty(Long loginId) {
        parentId = ObjectUtil.isNull(parentId) ? MenuUtil.DEF_PARENT_ID : parentId;
        return new BBudgetConfig(id,budgetType,configType, parentId, name);
    }

}
