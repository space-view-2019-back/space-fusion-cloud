package com.sf.basic.model.dto.dept;

import cn.hutool.core.util.ObjectUtil;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.sf.basic.model.entity.BDept;
import com.sf.basic.utils.MenuUtil;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;


/**
 * <p>
 *
 * </p>
 *
 * @author wh
 * @since 2024-02-21
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class SaveDeptDto {

    /**
     * ID
     */
    private Long id;

    /**
     * 部门名称
     */
    @NotBlank
    private String deptName;

    /**
     * 上级ID
     */
    private Long parentId;

    public BDept transEty() {
        if (isAdd()) {
            parentId = ObjectUtil.isNull(parentId) ? MenuUtil.DEF_PARENT_ID : parentId;
        }
        return new BDept(id, deptName, parentId);
    }

    @JsonIgnore
    public boolean isAdd() {
        return ObjectUtil.isNull(id);
    }

}
