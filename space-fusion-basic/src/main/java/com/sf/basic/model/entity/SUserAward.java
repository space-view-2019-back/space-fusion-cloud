package com.sf.basic.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.sf.basic.model.enums.UserCertificateTypeEnum;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 荣誉奖励档案表
 * </p>
 *
 * @author Wh
 * @since 2025-06-25
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("s_user_award")
public class SUserAward implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 用户ID（逻辑外键）
     */
    private Long userId;

    /**
     * 奖励名称
     */
    private String awardName;

    /**
     * 奖励类别 用户手输
     */
    private String awardType;

    /**
     * 获奖日期
     */
    private LocalDate awardDate;

    /**
     * 颁发机构
     */
    private String issueOrg;

    /**
     * 奖励描述
     */
    private String description;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

    /**
     * 创建人
     */
    private Long createUserId;

    /**
     * 更新人
     */
    private Long updateUserId;

    /**
     *  删除标记
     */
    private Boolean deleteFlag;

    /**
     * 附件
     */
    private String attachments;
}
