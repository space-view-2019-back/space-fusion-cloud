package com.sf.biz.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;

import com.sf.biz.model.enums.BudgetConfigTypeEnum;
import com.sf.biz.model.enums.BudgetTypeEnum;
import com.sf.biz.model.vo.budget.BudgetConfigPreviewDetailVO;
import com.sf.biz.model.vo.budget.BudgetConfigVO;
import lombok.*;
import lombok.experimental.Accessors;

/**
 * <p>
 * 
 * </p>
 *
 * @author Wh
 * @since 2025-11-14
 */
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("b_budget_config")
public class BBudgetConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;
    /**
     * 预算类型：0 项目  1部门
     */
    private BudgetTypeEnum budgetType;

    /**
     * 配置类型 0 常规 1 小计 2 合计 3 可输入
     */
    private BudgetConfigTypeEnum configType;

    /**
     * 父级ID
     */
    private Long parentId;

    /**
     * 名称
     */
    private String name;

    /**
     * 序号
     */
    private Integer sort;


    /**
     * 级别
     */
    private Integer level;

    /**
     * 序号路径
     */
    @TableField(exist = false)
    private String sortPath;

    public BBudgetConfig(Long id, BudgetTypeEnum budgetType, BudgetConfigTypeEnum configType, Long parentId, String name) {
        this.id = id;
        this.budgetType = budgetType;
        this.configType = configType;
        this.parentId = parentId;
        this.name = name;
    }

    public BudgetConfigVO transShow() {
        return new BudgetConfigVO(id,parentId, name,sort,level, configType);
    }

    public BudgetConfigPreviewDetailVO transPreview() {
        return new BudgetConfigPreviewDetailVO(configType,name,id,parentId,level,sort);
    }


    public void initPreviewKey(Integer parentSort) {
        this.sortPath =  String.format("%s_%s_%s",level, parentSort, sort);
    }
}
