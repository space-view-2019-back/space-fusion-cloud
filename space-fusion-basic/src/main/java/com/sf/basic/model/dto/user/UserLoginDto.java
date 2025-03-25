package com.sf.basic.model.dto.user;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserLoginDto {

    /**
     * 手机号
     */
    @NotBlank
    private String mobile;

    /**
     * 验证码
     */
    @NotBlank
    private String smsCode;

    /**
     * 授权码
     */
    @NotBlank
    private String authCode;

}
