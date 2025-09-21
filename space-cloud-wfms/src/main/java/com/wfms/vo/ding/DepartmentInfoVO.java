package com.wfms.vo.ding;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@ApiModel("用户信息")
public class DepartmentInfoVO {
    /**
     * 昵称
     */
    @ApiModelProperty(value = "昵称")
    private String nickname;


    /**
     * 职位
     */
    @ApiModelProperty(value = "职位")
    private String position;


    /**
     * 部门
     */
    @ApiModelProperty(value = "部门")
    private String department;

    /**
     * 头像
     */
    @ApiModelProperty(value = "头像")
    private String avatar;

    private Long userId;

    private String dingId;

    public DepartmentInfoVO(String nickname, String position, String avatar) {
        this.nickname = nickname;
        this.position = position;
        this.avatar = avatar;
    }
}
