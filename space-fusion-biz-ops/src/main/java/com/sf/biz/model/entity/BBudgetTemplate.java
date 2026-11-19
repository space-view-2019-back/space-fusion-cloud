package com.sf.biz.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sf.biz.model.enums.ProjectTypeEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * <p>
 * 项目预算模板
 * </p>
 * <p>预算科目树的归属对象：一个模板对应一棵科目树（b_budget_config.budget_template_id）。</p>
 *
 * @author Wh
 * @since 2026-11-16
 */
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@TableName("b_budget_template")
public class BBudgetTemplate extends BaseEntity {

    /**
     * 模板名称（必填，唯一）
     */
    private String name;

    /**
     * 模板说明
     */
    private String remark;

    /**
     * 排序
     */
    private Integer sort;

    /**
     * 适用项目类型：1-开拓项目（预研），2-立项项目（型号），NULL-通用
     */
    private ProjectTypeEnum projectType;

}
