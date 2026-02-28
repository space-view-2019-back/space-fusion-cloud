package com.sf.quality.model.dto;

import com.baomidou.mybatisplus.annotation.TableField;
import lombok.Data;

/**
 * 型号角色用户导入DTO
 * 用于Excel导入
 * 
 * @author Wh
 * @since 2025-12-25
 */
@Data
public class ModelRoleUserImportDTO {
    
    /**
     * 型号名称
     */
    @TableField("型号")
    private String modelName;
    
    /**
     * 职位(角色名称)
     */
    @TableField("职位")
    private String roleName;

    /**
     * 姓名
     */
    @TableField("姓名")
    private String nickname;
}

