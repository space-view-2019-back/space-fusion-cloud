package com.sf.biz.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.time.LocalDate;

/**
 * <p>
 * 项目周进展表
 * </p>
 * <p>
 * 一行 = 一个项目的一个周区间的进展内容。区间以「周期截止日」为唯一标识
 * （同一项目同一截止日只保留一条），周期起始日随行冗余，便于直接展示。
 * </p>
 * <p>
 * 数据来源：项目导入模板中的「本周工作进展（截至X月X日）」动态列，或后续手工填报。
 * </p>
 *
 * @author Wh
 * @since 2026-12-18
 */
@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("b_projects_weekly_progress")
public class BProjectsWeeklyProgress extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /**
     * 项目ID
     */
    private Long projectId;

    /**
     * 项目代号快照
     * <p>写入时的项目代号，便于历史记录留痕</p>
     */
    private String projectNumber;

    /**
     * 周期起始日（含）
     */
    private LocalDate periodStartDate;

    /**
     * 周期截止日（含）
     * <p>与项目ID共同构成唯一标识，导入重复执行不产生重复行</p>
     */
    private LocalDate periodEndDate;

    /**
     * 周进展内容
     */
    private String content;

    /**
     * 周期序号
     * <p>从 1 起按周期先后编排，便于前端按序展示</p>
     */
    private Integer sortNo;

    /**
     * 数据来源：1-导入，2-手工填报
     */
    private Integer source;

}
