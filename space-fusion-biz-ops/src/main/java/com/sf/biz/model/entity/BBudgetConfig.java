package com.sf.biz.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;

import com.sf.biz.model.enums.BudgetConfigTypeEnum;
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
     * 项目预算模板ID（b_budget_template.id），一棵科目树归属一个模板
     */
    private Long budgetTemplateId;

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
     * 科目编码（模板内唯一），导入优先按编码匹配
     */
    private String code;

    /**
     * 是否允许挂动态明细：1-允许（明细不入模板），0-不允许
     */
    private Integer allowDetail;

    /**
     * 导入匹配别名，多个用 | 分隔
     */
    private String matchAlias;

    /**
     * 序号路径
     */
    @TableField(exist = false)
    private String sortPath;

    public BBudgetConfig(Long id, Long budgetTemplateId, BudgetConfigTypeEnum configType, Long parentId, String name) {
        this.id = id;
        this.budgetTemplateId = budgetTemplateId;
        this.configType = configType;
        this.parentId = parentId;
        this.name = name;
    }

    public BudgetConfigVO transShow() {
        BudgetConfigVO vo = new BudgetConfigVO(id, parentId, name, sort, level, configType);
        vo.setCode(code);
        vo.setAllowDetail(allowDetail);
        vo.setMatchAlias(matchAlias);
        return vo;
    }

    public BudgetConfigPreviewDetailVO transPreview() {
        return new BudgetConfigPreviewDetailVO(configType,name,id,parentId,level,sort);
    }


    public void initPreviewKey(Integer parentSort) {
        this.sortPath =  String.format("%s_%s_%s",level, parentSort, sort);
    }
}
