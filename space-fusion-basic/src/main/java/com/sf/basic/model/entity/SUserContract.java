package com.sf.basic.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.sf.basic.model.enums.NotifyStatusEnum;
import com.sf.basic.model.enums.UserExtContractTypeEnum;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 合同档案
 * </p>
 *
 * @author Wh
 * @since 2025-06-25
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("s_user_contract")
public class SUserContract implements Serializable {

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
     * 合同公司
     */
    private String companyName;

    /**
     * 合同类型
     */
    private UserExtContractTypeEnum contractType;

    /**
     * 合同开始日期
     */
    private LocalDate startDate;

    /**
     * 合同结束日期
     */
    private LocalDate endDate;

    /**
     * 合同签订日期
     */
    private LocalDate signDate;

    /**
     * 合同终止日期
     */
    private LocalDate terminationDate;

    /**
     * 合同编号
     */
    private String contractNo;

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
     * 是否无固定期限劳动合同
     */
    private Boolean whetherOpenEnded;

    /**
     * 通知状态
     */
    private NotifyStatusEnum notifyStatus;

    /**
     * 系统备注
     */
    private String systemRemark;
}
