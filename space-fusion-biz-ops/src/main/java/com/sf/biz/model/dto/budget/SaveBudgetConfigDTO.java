package com.sf.biz.model.dto.budget;

import cn.hutool.core.util.ObjectUtil;
import com.sf.biz.model.dto.BaseDTO;
import com.sf.biz.model.entity.BBudgetConfig;
import com.sf.biz.model.enums.BudgetConfigTypeEnum;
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
     * 项目预算模板ID（b_budget_template.id）
     */
    @NotNull(message = "预算模板")
    private Long budgetTemplateId;

    /**
     * 配置类型 0 常规 1 小计 2 合计 3 可输入
     */
    @NotNull
    private BudgetConfigTypeEnum configType;

    /**
     * 科目编码（模板内唯一），导入优先按编码匹配
     */
    @Size(max = 64, message = "科目编码长度不能超过64字符")
    private String code;

    /**
     * 是否允许挂动态明细：1-允许，0-不允许；为空按 0 处理
     */
    private Integer allowDetail;

    /**
     * 导入匹配别名，多个用 | 分隔
     */
    @Size(max = 300, message = "别名长度不能超过300字符")
    private String matchAlias;


    public BBudgetConfig transEty(Long loginId) {
        parentId = ObjectUtil.isNull(parentId) ? MenuUtil.DEF_PARENT_ID : parentId;
        BBudgetConfig config = new BBudgetConfig(id, budgetTemplateId, configType, parentId, name);
        config.setCode(code);
        config.setAllowDetail(ObjectUtil.isNull(allowDetail) ? 0 : allowDetail);
        config.setMatchAlias(matchAlias);
        return config;
    }

}
