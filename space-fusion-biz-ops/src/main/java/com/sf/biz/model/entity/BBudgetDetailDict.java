package com.sf.biz.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * <p>
 * 常用明细字典：导入/手工填写过的明细名自动积累，供下拉与自动补全
 * </p>
 *
 * @author Wh
 * @since 2026-11-18
 */
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@TableName("b_budget_detail_dict")
public class BBudgetDetailDict extends BaseEntity {

    /**
     * 项目预算模板ID
     */
    private Long budgetTemplateId;

    /**
     * 一级科目ID
     */
    private Long configId;

    /**
     * 明细名
     */
    private String detailName;

    /**
     * 使用次数，用于排序
     */
    private Integer useCount;

    /**
     * 最近使用时间
     */
    private LocalDateTime lastUsedAt;

}
