package com.sf.basic.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.sf.basic.model.enums.DeptShowTypeEnum;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * <p>
 *
 * </p>
 *
 * @author JiaChengLai
 * @since 2024-10-15
 */
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("b_dept")
public class BDept implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 部门名称
     */
    private String deptName;

    /**
     * 排序
     */
    private Integer sort;

    /**
     * 上级ID
     */
    private Long parentId;


    private Long nodeId;

    private String text;

    private DeptShowTypeEnum showType;

    public BDept(Long id, String deptName, Long parentId) {
        this.id = id;
        this.deptName = deptName;
        this.parentId = parentId;
        this.showType = DeptShowTypeEnum.BASIC;
    }
}
