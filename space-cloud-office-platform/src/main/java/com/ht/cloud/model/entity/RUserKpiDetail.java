package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import com.ht.cloud.enums.ExamProcessNodeEnum;
import com.ht.cloud.enums.KpiUserKpiDetailStatusEnum;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 用户绩效考核详情
 * </p>
 *
 * @author Wh
 * @since 2025-06-10
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("r_user_kpi_detail")
public class RUserKpiDetail implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    private Long id;

    /**
     * KPI考核ID
     */
    private Long userKpiId;

    /**
     * KPI考核节点ID
     */
    private Long kpiProcessId;

    /**
     * KPI考核节点类型（缓存）
     */
    private ExamProcessNodeEnum kpiProcessNodeType;

    /**
     * KPI考核节点序号（缓存）
     */
    private Integer kpiProcessNodeSort;

    /**
     * 当前考核用户ID
     */
    private Long examUserId;

    /**
     * 评语
     */
    private String comment;

    /**
     * 得分
     */
    private Integer score;

    /**
     * 附件
     */
    private String attachments;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 指定评分人
     */
    private Long assigneeUserId;

    /**
     * 处理人
     */
    private Long handleBy;


    /**
     * 处理时间
     */
    private LocalDateTime handleAt;

    /**
     * 状态
     */
    private KpiUserKpiDetailStatusEnum status;

    /**
     * 指标模板ID(冗余)
     */
    private Long indicatorTemplateId;

}
