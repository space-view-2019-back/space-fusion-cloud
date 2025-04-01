package com.sf.core.model.vo.user;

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
     * 处理时间
     */
    private String department;

    /**
     * 钉钉ID
     */
    private String dingId;

    /**
     * 钉钉ID
     */
    private String dingUnionId;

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
