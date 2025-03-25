package com.sf.basic.model.dto.user;

import com.sf.basic.model.enums.GenderEnum;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class RegUserDTO {

    /**
     * 用户账号
     */
    @NotBlank(message = "账号不能为空")
    private String username;

    /**
     * 用户姓名
     */
    @NotBlank(message = "昵称不能为空")
    private String nickname;

    /**
     * 用户密码
     */
    @NotBlank(message = "密码不能为空")
    private String password;

    /**
     * 用户手机号
     */
    @NotBlank(message = "手机号不能为空")
    private String mobile;


    /**
     * 用户邮箱
     */
    @NotBlank(message = "用户邮箱不能为空")
    private String email;

    /**
     * 用户座机
     */
    private String telephone;

    /**
     * 用户职位
     */
    @NotBlank(message = "职位不能为空")
    private String position;

    /**
     * 部门
     */
    @NotBlank(message = "部门不能为空")
    private String department;


    /**
     * 性别 0-未知 1-男 2-女
     */
    private GenderEnum gender = GenderEnum.UNKNOWN;


    /**
     * 来源，公司内部/23所/寰宇/空间中心等
     */
    @NotBlank(message = "来源不能为空")
    private String source;

}
