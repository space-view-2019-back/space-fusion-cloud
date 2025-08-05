//package com.wfms.dto.user;
//
//import cn.hutool.core.util.ObjectUtil;
//import com.wfms.entity.SUser;
//import com.wfms.enums.UserRoleEnum;
//import com.wfms.util.RegexUtil;
//import io.swagger.annotations.ApiModelProperty;
//import lombok.AllArgsConstructor;
//import lombok.Data;
//import lombok.NoArgsConstructor;
//
//import jakarta.validation.constraints.NotBlank;
//import jakarta.validation.constraints.NotNull;
//import jakarta.validation.constraints.Pattern;
//
//@Data
//@AllArgsConstructor
//@NoArgsConstructor
//public class UserDTO {
//
//    @ApiModelProperty("id")
//    private Long id;
//
//    @NotBlank(message = "昵称")
//    @ApiModelProperty("昵称")
//    private String nickname;
//
//    @ApiModelProperty("职位")
//    private String position;
//
//    @ApiModelProperty("部门ID")
//    @NotNull(message = "部门ID")
//    private Long deptId;
//    /**
//     * 用户手机号
//     */
//    @NotBlank(message = "手机号")
//    @ApiModelProperty("手机号")
//    @Pattern(regexp = RegexUtil.MOBILE_REG, message = "手机号格式不正确")
//    private String mobile;
//
//    /**
//     * 角色
//     */
//    @NotNull(message = "角色")
//    @ApiModelProperty("角色")
//    private UserRoleEnum role;
//
//    /**
//     * 分组
//     */
//    @NotBlank(message = "专业组")
//    @NotBlank(message = "专业组")
//    private String techGroup;
//
//    public boolean isAdd() {
//        return ObjectUtil.isNull(id);
//    }
//
//    public SUser trEty() {
//        return new SUser(id, nickname, mobile, role, techGroup, deptId);
//    }
//}
