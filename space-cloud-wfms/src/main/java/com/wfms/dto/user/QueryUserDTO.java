//package com.wfms.dto.user;
//
//import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
//import com.fasterxml.jackson.annotation.JsonProperty;
//import com.wfms.entity.SUser;
//import io.swagger.annotations.ApiModelProperty;
//import lombok.AllArgsConstructor;
//import lombok.Data;
//import lombok.EqualsAndHashCode;
//import lombok.NoArgsConstructor;
//
//import java.util.List;
//
//@Data
//@AllArgsConstructor
//@NoArgsConstructor
//@EqualsAndHashCode(callSuper = false)
//public class QueryUserDTO extends Page<SUser> {
//
//    /**
//     *
//     */
//    private static final long serialVersionUID = 1L;
//
//    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
//    @ApiModelProperty("手机号")
//    private String mobile;
//
//    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
//    @ApiModelProperty("用户名")
//    private String nickname;
//
//    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
//    private Integer status;
//
//    @ApiModelProperty("角色ID")
//    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
//    private List<String> roleIds;
//
//    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
//    @ApiModelProperty("部门ID")
//    private Long deptId;
//
//    @ApiModelProperty("角色名")
//    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
//    private String role;
//
//    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
//    private List<String> techGroupList;
//
//    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
//    @ApiModelProperty("用户组")
//    private String likeTechGroup;
//
//    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
//    private boolean isQueryDetail = false;
//
//}
