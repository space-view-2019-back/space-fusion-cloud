package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 用户绩效考核详情指标评分表
 * </p>
 *
 * @author Wh
 * @since 2025-06-29
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("r_user_kpi_detail_indicator_comment")
public class RUserKpiDetailIndicatorComment implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    private Long id;

    /**
     * 原所属评分模板id
     */
    private Long templateId;

    /**
     * 原模板指标id
     */
    private Long templatesWeightId;

    /**
     * 评分
     */
    private BigDecimal score;

    /**
     * 完成情况描述
     */
    private String completeDescription;

    /**
     * 评分上传附件集合(JSON)
     */
    private String attachments;

    /**
     * 用户绩效考核详情表id
     */
    private Long userKpiDetailId;

    /**
     * 快照模板指标id，只有提交了才有快照，草稿没有
     */
    private Long snapshotTemplatesWeightId;

    /**
     * 用户绩效考核表id
     */
    private Long userKpiId;
}
