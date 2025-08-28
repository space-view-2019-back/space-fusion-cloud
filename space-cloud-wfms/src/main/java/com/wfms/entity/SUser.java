package com.wfms.entity;

import cn.hutool.core.date.DatePattern;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.wfms.enums.UserRoleEnum;
import com.wfms.enums.UserStatusEnum;
import com.wfms.vo.user.UserSelectVO;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 *
 * </p>
 *
 * @author wh
 * @since 2023-01-03
 */
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class SUser implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 用户名
     */
    private String username;

    /**
     * 昵称
     */
    private String nickname;

    /**
     * 手机号
     */
    private String mobile;

    /**
     * 创建时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime createTime;

    /**
     * 状态
     */
    private UserStatusEnum status;

    /**
     * 角色
     */
    private UserRoleEnum role;

    /**
     * 分组
     */
    private String techGroup;

    /**
     * 最近一次登录时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime lastLoginTime;

    /**
     * 在线状态
     */
    @TableField(exist = false)
    private boolean onLine = false;

    /**
     * 钉钉ID
     */
    private String dingId;

    /**
     * 部门
     */
    private Long deptId;

    /**
     * 用户头像地址，支持OBS/URL
     */
    private String avatar;

    /**
     * 职位
     */
    private String position;

    /**
     * 最近一次的登录日志
     */
    @TableField(exist = false)
    private SUserLoginLog lastLoginLog;

    /**
     * WBS3级做标记用
     */
    @TableField(exist = false)
    private Integer index;

    public SUser(Long id) {
        this.id = id;
    }

    public SUser(String nickname, String avatar, String mobile, String position, String dingId) {
        this.nickname = nickname;
        this.avatar = avatar;
        this.mobile = mobile;
        this.position = position;
        this.dingId = dingId;
        this.status = UserStatusEnum.ENABLED;
        this.createTime = LocalDateTime.now();
        this.role = UserRoleEnum.COMMON_USER;
    }

    public SUser(Long id, String nickname, String mobile, UserRoleEnum role, String techGroup, Long deptId) {
        this.id = id;
        this.nickname = nickname;
        this.mobile = mobile;
        this.role = role;
        this.techGroup = techGroup;
        this.deptId = deptId;
    }

    public UserSelectVO transSelect() {
        return UserSelectVO.userVo(nickname, id, techGroup);
    }
}
