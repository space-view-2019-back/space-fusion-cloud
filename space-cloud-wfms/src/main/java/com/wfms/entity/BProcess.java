package com.wfms.entity;

import cn.hutool.core.date.DatePattern;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.wfms.enums.ProcessNodeStatusEnum;
import com.wfms.vo.SelectVO;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 *
 * </p>
 *
 * @author wh
 * @since 2023-01-30
 */
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class BProcess implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 型号Id
     */
    private Long styleId;

    /**
     * 专业组
     */
    private String techGroup;

    /**
     * 分系统名称
     */
    private String systemGroup;


    /**
     * 流程名称
     */
    private String name;

    /**
     * 状态
     */
    private ProcessNodeStatusEnum status = ProcessNodeStatusEnum.UN_START;

    /**
     * 默认审核人
     */
    private Long defApplyUserId;

    /**
     * 添加人
     */
    private Long createUserId;

    /**
     * 添加时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime createTime;

    /**
     * 更新人
     */
    private Long updateUserId;

    /**
     * 预计工期（小时）
     */
    private Integer workTotal;

    /**
     * 更新时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime updateTime;

    /**
     * 开始时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime startTime;

    /**
     * 结束时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime endTime;

    /**
     * 图例描述1
     */
    private String starDesc;

    /**
     * 图例描述2
     */
    private String squareDesc;


    private String holidayCfg;

    /**
     * 图例描述3
     */
    private String triangleDesc;

    /**
     * 抄送人ids
     */
    private String copySendUserIds;

    @TableField(exist = false)
    private SUser createUser;

    @TableField(exist = false)
    private SUser updateUser;

    @TableField(exist = false)
    private SUser defApplyUser;

    public SelectVO transSelect() {
        return SelectVO.SignVo(name, id);
    }

}
