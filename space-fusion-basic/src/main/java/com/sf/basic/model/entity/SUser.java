package com.sf.basic.model.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;

import com.sf.basic.constant.SystemGlobalConstant;
import com.sf.basic.model.enums.GenderEnum;
import com.sf.basic.model.enums.SmsDisabledEnum;
import com.sf.basic.model.enums.UserStatusEnum;
import com.sf.core.model.enums.OfficeStatusEnum;
import com.sf.core.model.enums.UserRoleEnum;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serializable;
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
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class SUser implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-雪花算法
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 用户账号
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String username;

    /**
     * 用户名称
     */
    private String nickname;

    /**
     * 用户密码
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String password;

    /**
     * 用户头像地址，支持OBS/URL
     */
    private String avatar;

    /**
     * 性别 0-未知 1-男 2-女
     */
    private GenderEnum gender = GenderEnum.UNKNOWN;

    /**
     * 来源，公司内部/23所/寰宇/空间中心等
     */
    private String source;

    /**
     * 手机号
     */
    private String mobile;

    /**
     * 部门ID
     */
    private Long deptId;

    /**
     * 职位
     */
    private String position;

    /**
     * 创建时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;

    /**
     * 登录信息（最近一次）
     */
    private String loginInfo;

    /**
     * 用户状态，0-禁用 1-正常 2-审核中 3-风险
     */
    private UserStatusEnum status;

    /**
     * 用户角色
     */
    private UserRoleEnum role;


    private Long createdBy;

    /**
     * 钉钉ID
     */
    private String dingId;

    /**
     * 申请人ID
     */
    private Long applyAt;

    /**
     * 值班日期
     */
    @TableField(exist = false)
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private LocalDateTime caretakerTime;

    /**
     * 在线状态
     */
    @TableField(exist = false)
    private boolean onLine = false;

    /**
     * 部门ID路径
     */
    @TableField(exist = false)
    private List<Long> deptPathList;

    /**
     * 部门
     */
    @TableField(exist = false)
    private String department;

    /**
     * 是否为内部登录
     */
    @TableField(exist = false)
    private boolean intranetAccess;

    /**
     * 是否为正式环境
     */
    @TableField(exist = false)
    private boolean prod;

    /**
     * 钉钉ID
     */
    private String dingUnionId;

    /**
     * 上级ID
     */
    private Long parentId;

    /**
     * 业务上级
     */
    private Long buParentId;

    /**
     * 人事ID
     */
    private String hrId;

    /**
     * 在职状态
     */
    private OfficeStatusEnum officeStatus;

    /**
     * 发送验证码标识 0-正常 1-禁用
     */
    private SmsDisabledEnum smsDisabled;


    /**
     * 部门Id列表
     */
    @TableField(exist = false)
    private List<Long> deptIdList;

    /**
     * 任职列表
     */
    @TableField(exist = false)
    private List<String> deptList;

    /**
     * 同步时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime syncTime;

    public SUser(String username, String nickname, String password, String avatar, GenderEnum gender, String source, String mobile, Long deptId, String position, UserRoleEnum role, String dingId) {
        this.username = username;
        this.nickname = nickname;
        this.password = password;
        this.avatar = avatar;
        this.gender = gender;
        this.source = source;
        this.mobile = mobile;
        this.deptId = deptId;
        this.position = position;
        this.role = role;
        this.dingId = dingId;
        this.createTime = LocalDateTime.now();
        this.status = UserStatusEnum.ENABLED;
    }


    public SUser(String nickname, String avatar, String mobile, String position, String dingId, String dingUnionId, Long deptId) {
        this.nickname = nickname;
        this.deptId = deptId;
        this.avatar = avatar;
        this.mobile = mobile;
        this.source = SystemGlobalConstant.SYSTEM_COM_SOURCE;
        this.position = position;
        this.dingId = dingId;
        this.dingUnionId = dingUnionId;
        this.role = UserRoleEnum.COMMON;
        this.createTime = LocalDateTime.now();
        this.status = UserStatusEnum.ENABLED;
        this.officeStatus = OfficeStatusEnum.WORK;
        this.deptIdList = new ArrayList<>();
        this.deptIdList.add(deptId);
    }


    public UserBasicInfoVo transBasic() {
        UserBasicInfoVo userBasicInfoVo = new UserBasicInfoVo(id, nickname, avatar, department, dingId);
        userBasicInfoVo.setDingUnionId(dingUnionId);
        userBasicInfoVo.setDeptId(deptId);
        userBasicInfoVo.setParentId(parentId);
        userBasicInfoVo.setPosition(position);
        userBasicInfoVo.setBuParentId(buParentId);
        userBasicInfoVo.setMobile(mobile);
        return userBasicInfoVo;
    }

    public List<RUserDept> transDeptEty() {
        return deptIdList.stream().map(deptId-> new RUserDept(id,deptId)).toList();
    }

}
