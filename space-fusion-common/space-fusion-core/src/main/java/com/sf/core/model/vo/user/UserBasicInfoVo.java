package com.sf.core.model.vo.user;

import com.baomidou.mybatisplus.annotation.TableField;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UserBasicInfoVo {

    /**
     * 头像
     */
    @NotNull
    private Long id;

    /**
     * 昵称
     */
    private String nickname;

    /**
     * 头像
     */
    private String avatar;

    /**
     * 组长标识
     */
    private Boolean leader;

    /**
     * 部门
     */
    private String department;

    /**
     * 顶层部门ID
     */
    private Long rootDeptId;

    /**
     * 钉钉ID
     */
    private String dingId;

    /**
     * 钉钉ID
     */
    private String dingUnionId;

    /**
     * 部门id
     */
    private Long deptId;

    /**
     * 职位
     */
    private String position;

    /**
     * 上级
     */
    private Long parentId;

    /**
     * 业务上级
     */
    private Long buParentId;

    /**
     * 专业组，用在看板
     */
    private String techGroup;

    public UserBasicInfoVo(Long id, String nickname, String avatar, String dingId) {
        this.id = id;
        this.nickname = nickname;
        this.avatar = avatar;
        this.dingId = dingId;
    }

    public UserBasicInfoVo(Long id, String nickname, String avatar, String department, String dingId) {
        this.id = id;
        this.nickname = nickname;
        this.avatar = avatar;
        this.department = department;
        this.dingId = dingId;
    }
}
