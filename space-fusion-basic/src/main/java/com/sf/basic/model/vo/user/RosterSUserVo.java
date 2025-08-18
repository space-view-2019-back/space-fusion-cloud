package com.sf.basic.model.vo.user;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.sf.basic.constant.SystemGlobalConstant;
import com.sf.basic.model.entity.BUserInfo;
import com.sf.basic.model.entity.BUserInfoEdu;
import com.sf.basic.model.entity.RUserDept;
import com.sf.basic.model.entity.SUser;
import com.sf.basic.model.enums.GenderEnum;
import com.sf.basic.model.enums.UserExtContractTypeEnum;
import com.sf.basic.model.enums.UserStatusEnum;
import com.sf.core.model.enums.OfficeStatusEnum;
import com.sf.core.model.enums.UserRoleEnum;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * <p>
 *
 * </p>
 *
 * @author JiachengLai
 * @since 2022-06-09
 */
@Data
public class RosterSUserVo extends SUser {
    /**
     * 用户扩展信息
     */
    @TableField(exist = false)
    private BUserInfo userInfo;

    /**
     * 教育信息列表
     */
    @TableField(exist = false)
    private List<BUserInfoEdu> userInfoEduList;

    /**
     * 入公司时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @TableField(exist = false)
    private LocalDate joinCompanyDate;

    /**
     * 用工方式（合同类型）
     */
    @TableField(exist = false)
    private UserExtContractTypeEnum contractType;

    /**
     * 合同开始时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @TableField(exist = false)
    private LocalDate contractStartDate;

    /**
     * 合同结束时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @TableField(exist = false)
    private LocalDate contractEndDate;

    /**
     * 合同签订次数
     */
    @TableField(exist = false)
    private Long contractSignCount;

    /**
     * 最高学历
     */
    @TableField(exist = false)
    private String highestEducation;
}
