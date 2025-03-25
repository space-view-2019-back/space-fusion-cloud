package com.sf.basic.model.dto.user;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserReCaptchaDto {

    /**
     * 手机号
     */
    @NotBlank
    private String mobile;

    /**
     * google令牌
     */
    @NotBlank
    private String googleResponse;

}
