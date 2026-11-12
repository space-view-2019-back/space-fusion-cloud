package com.sf.biz.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

/**
 * <p>
 * 项目任务来源（多值子表）
 * </p>
 *
 * @author Wh
 * @since 2026-11-10
 */
@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("r_projects_task_source")
public class RProjectsTaskSource extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /**
     * 项目ID
     * <p>必填；所属项目</p>
     */
    private Long projectId;

    /**
     * 任务来源
     * <p>必填；委托方或需求提出方单位名称，最长 200 字；支持选择已有单位或新增自定义单位</p>
     */
    private String sourceName;

    /**
     * 排序号
     * <p>非必填；按录入顺序升序，默认 0</p>
     */
    private Integer sortOrder;
}
