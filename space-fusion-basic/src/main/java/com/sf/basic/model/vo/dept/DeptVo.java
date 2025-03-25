package com.sf.basic.model.vo.dept;


import com.sf.basic.model.entity.BDept;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;


@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class DeptVo {

    /**
     * id
     */
    private Long id;

    /**
     * 部门名称
     */
    private String deptName;

    /**
     * 上级ID
     */
    private Long parentId;


    /**
     * 子节点
     */
    private List<DeptVo> children;

    public DeptVo(Long id, String deptName, Long parentId) {
        this.id = id;
        this.deptName = deptName;
        this.parentId = parentId;
        children = new ArrayList<>();
    }

    public static DeptVo transVo(BDept dept) {
        DeptVo deptVo = new DeptVo(dept.getId(), dept.getDeptName(), dept.getParentId());
        return deptVo;
    }

}
