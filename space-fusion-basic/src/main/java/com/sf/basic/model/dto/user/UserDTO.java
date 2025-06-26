package com.sf.basic.model.dto.user;

import com.sf.basic.model.entity.SUser;
import com.sf.basic.model.enums.GenderEnum;
import com.sf.core.model.enums.UserRoleEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UserDTO {


    /**
     * 主键-int8雪花算法
     */
    private Long id;

    /*========API信息========*/
    /**
     * 用户账号
     */
    private String username;

    /**
     * 用户密码
     */
    private String password;


    /**
     * 用户姓名
     */
    @NotBlank
    private String nickname;

    /**
     * 用户手机号
     */
    @NotBlank
    private String mobile;

    /**
     * 用户头像URL
     */
    private String avatar;


    /**
     * 用户职位
     */
    private String position;

    /**
     * 部门Id
     */
    @NotNull
    private Long deptId;


    /**
     * 申请人ID
     */
    private Long applyAt;


    /**
     * 钉钉ID
     */
    private String dingId;


    /**
     * 性别 0-未知 1-男 2-女
     */
    private GenderEnum gender = GenderEnum.UNKNOWN;

    /**
     * 来源，公司内部/23所/寰宇/空间中心等
     */
    private String source;

    /**
     * 橘色
     */
    @NotNull
    private UserRoleEnum role;

    /**
     * 上级id
     */
    private Long parentId;

    /**
     * 用户拓展数据
     */
    private UserExtDTO userExtDTO;

    public SUser transEty(Long createAt) {
        SUser sUser = new SUser(username, nickname, password, avatar, gender, source, mobile, deptId, position, role, dingId, parentId);
        sUser.setApplyAt(applyAt);
        sUser.setCreatedBy(createAt);
        return sUser;
    }

    public CheckAccountDTO checkAccountDTO() {
        return new CheckAccountDTO(id, mobile);
    }

}
