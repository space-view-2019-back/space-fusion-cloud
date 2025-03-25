package com.sf.basic.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * <p>
 *
 * </p>
 *
 * @author JiachengLai
 * @since 2022-08-01
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class SReleaseLog implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-int8雪花算法
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 标题
     */
    private String title;

    /**
     * 内容
     */
    private String content;

    /**
     * 插入时间
     */
    private LocalDateTime insertTime;


    /**
     * 插入人
     */
    private Long insertUserId;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

    /**
     * 发布时间
     */
    private LocalDate releaseTime;

    /**
     * 发布人
     */
    private Long releaseUserId;

    /**
     * 别名ID
     */
    @TableField(exist = false)
    private String aliasId;

}
