package com.wfms.bo;

import com.wfms.util.RegexUtil;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

@Data
@NoArgsConstructor
@ApiModel("手机号登录实体")
public class UserLoginBO {

    @ApiModelProperty(value = "手机号", required = true, example = "136XXXXXXXXX")
    @NotBlank(message = "手机号必填")
    @Pattern(regexp = RegexUtil.MOBILE_REG)
    private String mobile;

    @ApiModelProperty(value = "验证码", required = true, example = "123456")
    @NotBlank(message = "验证码必填")
    private String smsCode;

}
