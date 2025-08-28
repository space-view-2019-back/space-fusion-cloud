//package com.wfms.dto.dept;
//
//import cn.hutool.core.util.ObjectUtil;
//import com.fasterxml.jackson.annotation.JsonIgnore;
//import com.wfms.constant.SystemGlobalConstant;
//import com.wfms.entity.BDept;
//import com.wfms.enums.DeptType;
//import io.swagger.annotations.ApiModelProperty;
//import lombok.AllArgsConstructor;
//import lombok.Data;
//import lombok.EqualsAndHashCode;
//import lombok.NoArgsConstructor;
//
//import jakarta.validation.constraints.NotNull;
//
///**
// * <p>
// *
// * </p>
// *
// * @author wh
// * @since 2024-02-21
// */
//@Data
//@NoArgsConstructor
//@AllArgsConstructor
//@EqualsAndHashCode(callSuper = false)
//public class SaveDeptDto {
//
//    @ApiModelProperty("修改必填")
//    private Long id;
//
//    /**
//     * 部门名称
//     */
//    @ApiModelProperty("部门名称")
//    @NotNull(message = "部门名称")
//    private String deptName;
//
//    /**
//     * 上级ID
//     */
//    @ApiModelProperty("上级ID")
//    private Long parentId;
//
//    /**
//     * 层级类型
//     */
//    @ApiModelProperty("层级类型")
//    @NotNull(message = "层级类型")
//    private DeptType deptType;
//
//    public BDept transEty() {
//        parentId = ObjectUtil.isNull(parentId) ? SystemGlobalConstant.DEF_PARENT_ID : parentId;
//        BDept dept = new BDept(id, deptName, parentId, deptType);
//        dept.setDeptInfo(deptName);
//        return dept;
//    }
//
//    @JsonIgnore
//    public boolean isAdd() {
//        return ObjectUtil.isNull(id);
//    }
//
//}
