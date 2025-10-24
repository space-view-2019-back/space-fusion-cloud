package com.sf.form.model.vo;

import com.sf.form.model.entity.BWaveRole;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 角色定义表VO
 *
 * @author Wh
 * @since 2025-10-24
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class BWaveRoleVO extends BWaveRole {

    /**
     * 创建人姓名
     */
    private String createByName;

    /**
     * 更新人姓名
     */
    private String updateByName;
}
