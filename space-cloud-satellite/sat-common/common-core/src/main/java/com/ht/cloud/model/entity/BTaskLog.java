package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 *
 * </p>
 *
 * @author JiachengLai
 * @since 2021-07-16
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class BTaskLog implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-int8雪花算法
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 日志类型
     */
    private String type;

    /**
     * 日志内容
     */
    private String content;

    /**
     * 日志填写人id，对应s_user表id
     */
    private Long userId;

    /**
     * 任务类型，1-测控圈次 2-数传任务 3-成像任务
     */
    private Integer taskType;

    /**
     * 根据任务类型对应到各任务表id
     */
    private Long taskId;

    /**
     * 日志插入时间
     */
    private LocalDateTime insertTime;


}
