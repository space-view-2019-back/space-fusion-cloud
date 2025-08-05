//package com.wfms.vo.dept;
//
//import com.wfms.entity.BDept;
//import com.wfms.enums.DeptType;
//import com.wfms.vo.user.UserSelectVO;
//import io.swagger.annotations.ApiModelProperty;
//import lombok.AllArgsConstructor;
//import lombok.Data;
//import lombok.EqualsAndHashCode;
//import lombok.NoArgsConstructor;
//
//import jakarta.validation.constraints.NotNull;
//import java.util.ArrayList;
//import java.util.List;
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
//public class DeptVo {
//
//    @ApiModelProperty("id")
//    private Long id;
//
//    @NotNull(message = "部门名称")
//    private String deptName;
//
//    @ApiModelProperty("上级ID")
//    private Long parentId;
//
//    @ApiModelProperty("层级类型")
//    private DeptType deptType;
//
//    @ApiModelProperty("子节点")
//    private List<DeptVo> children;
//
//    public DeptVo(Long id, String deptName, Long parentId, DeptType deptType) {
//        this.id = id;
//        this.deptName = deptName;
//        this.parentId = parentId;
//        this.deptType = deptType;
//        if (DeptType.DEPT.equals(deptType)) {
//            children = new ArrayList<>();
//        }
//    }
//
//    public static DeptVo transVo(BDept dept) {
//        return new DeptVo(dept.getId(), dept.getDeptName(), dept.getParentId(), dept.getDeptType());
//    }
//
//    public static UserSelectVO transSelectVo(BDept dept) {
//        return new UserSelectVO(dept.getDeptName(), dept.getId());
//    }
//}
