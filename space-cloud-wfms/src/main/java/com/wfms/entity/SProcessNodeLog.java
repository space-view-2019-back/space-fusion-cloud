package com.wfms.entity;

import cn.hutool.core.date.DatePattern;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.wfms.enums.ProcessNodeLogTypeEnum;
import lombok.*;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 *
 * </p>
 *
 * @author wh
 * @since 2023-01-30
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class SProcessNodeLog implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * id
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 流程节点ID
     */
    private Long nodeId;

    /**
     * 主流程ID
     */
    private Long processId;


    /**
     * 日志类型
     */
    private ProcessNodeLogTypeEnum logType;

    /**
     * 描述
     */
    private String description;

    /**
     * 创建人
     */
    private Long createUserId;

    /**
     * 改变之前的值
     */
    private Long beforeValue;

    /**
     * 当前值
     */
    private Long nowValue;

    private Boolean isDelay;

    /**
     * 创建时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime createTime;


    @TableField(exist = false)
    private String betweenTime;

}
