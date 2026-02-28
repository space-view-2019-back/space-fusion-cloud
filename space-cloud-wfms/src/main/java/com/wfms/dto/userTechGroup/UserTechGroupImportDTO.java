package com.wfms.dto.userTechGroup;

import lombok.Data;

/**
 * 用户专业组 Excel 导入 DTO
 * Excel 列名：姓名、专业组
 */
@Data
public class UserTechGroupImportDTO {

    /**
     * 用户姓名（对应 Excel 列：姓名）
     */
    private String nickname;

    /**
     * 专业组（对应 Excel 列：专业组）
     */
    private String techGroup;
}
