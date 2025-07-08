package com.ht.cloud.model.entity;

import cn.hutool.core.date.DatePattern;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.enums.TrainingStatusEnum;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 
 * </p>
 *
 * @author Wh
 * @since 2025-06-26
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@TableName("b_training")
public class BTraining implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 雪花ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 标题
     */
    private String title;

    /**
     * 分类ID
     */
    private Long categoryId;

    /**
     * 培训开始时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATE_PATTERN)
    private LocalDateTime trainStartTime;

    /**
     * 培训结束时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATE_PATTERN)
    private LocalDateTime trainEndTime;

    /**
     * 提前XX分钟通知
     */
    private Integer beforeNotifyMinute;

    /**
     * 创建人
     */
    private Long createdBy;

    /**
     * 状态
     */
    private TrainingStatusEnum status;

    /**
     * 分配信息
     */
    private String assignInfo;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 创建人
     */
    @TableField(exist = false)
    private UserBasicInfoVo creatInfo;

    public BTraining(Long id, String title, Long categoryId, LocalDateTime trainStartTime, LocalDateTime trainEndTime, Integer beforeNotifyMinute) {
        this.id = id;
        this.title = title;
        this.categoryId = categoryId;
        this.trainStartTime = trainStartTime;
        this.trainEndTime = trainEndTime;
        this.beforeNotifyMinute = beforeNotifyMinute;
    }
}
