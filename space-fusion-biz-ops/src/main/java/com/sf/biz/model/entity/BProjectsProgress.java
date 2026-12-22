package com.sf.biz.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

/**
 * <p>
 * 项目进展填报记录表
 * </p>
 * <p>
 * 每次填报写入一条记录，保存当期进展、下期计划与填报人；历史记录只追加不覆盖，便于追溯各期进展。
 * </p>
 *
 * @author Wh
 * @since 2026-12-17
 */
@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("b_projects_progress")
public class BProjectsProgress extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /**
     * 项目ID
     */
    private Long projectId;

    /**
     * 项目代号快照
     * <p>填报时的项目代号，便于历史记录留痕</p>
     */
    private String projectNumber;

    /**
     * 当期进展
     * <p>必填；本期的进展说明</p>
     */
    private String currentProgress;

    /**
     * 下期计划
     * <p>必填；下期的计划安排</p>
     */
    private String nextPlan;

}
