package com.sf.basic.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.sf.basic.model.enums.NotifyStatusEnum;
import com.sf.basic.model.enums.UserCertificateSideTypeEnum;
import com.sf.basic.model.enums.UserCertificateTypeEnum;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 员工证书档案表
 * </p>
 *
 * @author Wh
 * @since 2025-06-25
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("s_user_certificate")
public class SUserCertificate implements Serializable {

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
     * 证书名称
     */
    private String certificateName;

    /**
     * 证书编号
     */
    private String certificateNo;

    /**
     * 发证机构
     */
    private String issueOrg;

    /**
     * 发证日期
     */
    private LocalDate issueDate;

    /**
     * 到期日期(也是复审时间)
     */
    private LocalDate expireDate;

    /**
     * 证书描述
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
     * 证照类型
     */
    private UserCertificateTypeEnum type;

    /**
     *  删除标记
     */
    private Boolean deleteFlag;

    /**
     * 附件
     */
    private String attachments;

    /**
     * 通知状态
     */
    private NotifyStatusEnum notifyStatus;

    /**
     * 系统备注
     */
    private String systemRemark;

    /**
     * 内外部类型
     */
    private UserCertificateSideTypeEnum sideType;

    /**
     * 是否需要复审
     */
    private Boolean whetherNeedReview;
}
