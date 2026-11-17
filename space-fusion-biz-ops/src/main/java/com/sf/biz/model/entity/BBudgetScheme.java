package com.sf.biz.model.entity;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import com.sf.biz.model.bo.DiffJsonData;
import lombok.*;
import lombok.experimental.Accessors;

/**
 * <p>
 * 
 * </p>
 *
 * @author Wh
 * @since 2025-11-20
 */
@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("b_budget_scheme")
public class BBudgetScheme extends BaseVersionEntity {

    /**
     * 项目预算模板ID（b_budget_template.id）
     */
    private Long budgetTemplateId;

    /**
     * 项目ID
     */
    private Long projectId;

    /**
     * 名称
     */
    private String schemeName;

    /**
     * 计划JSON
     */
    private String schemeJson;

    /**
     * 更改JSON
     */
    @TableField(exist = false)
    private Map<Long, DiffJsonData> diffJsonData = new HashMap<>();


}
