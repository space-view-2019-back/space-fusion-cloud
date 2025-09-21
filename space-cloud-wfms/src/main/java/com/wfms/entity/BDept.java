//package com.wfms.entity;
//
//import cn.hutool.core.util.StrUtil;
//import com.baomidou.mybatisplus.annotation.IdType;
//import com.baomidou.mybatisplus.annotation.TableId;
//import com.wfms.enums.DeptType;
//import lombok.Data;
//import lombok.EqualsAndHashCode;
//import lombok.NoArgsConstructor;
//
//import java.io.Serializable;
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
//@EqualsAndHashCode(callSuper = false)
//public class BDept implements Serializable {
//
//    private static final long serialVersionUID = 1L;
//
//    /**
//     * ID
//     */
//    @TableId(type = IdType.ASSIGN_ID)
//    private Long id;
//
//    /**
//     * 部门名称
//     */
//    private String deptName;
//
//    /**
//     * 部门全称
//     */
//    private String deptInfo;
//
//    /**
//     * 上级ID
//     */
//    private Long parentId;
//
//    /**
//     * 层级类型
//     */
//    private DeptType deptType;
//
//    public BDept(Long id, String deptName, Long parentId, DeptType deptType) {
//        this.id = id;
//        this.deptName = deptName;
//        this.parentId = parentId;
//        this.deptType = deptType;
//    }
//
//    public void appendDeptInfo(String dept) {
//        deptInfo = dept + StrUtil.DASHED + deptInfo;
//    }
//}
