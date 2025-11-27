package com.sf.schedule.model.dto;

import com.sf.schedule.model.enums.ProcessFormPropertiesEditPermTypeEnum;
import lombok.Data;

@Data
public class DingTalkProcessNodeFormPropertiesEditPerm {

    /**
     * 表名
     */
    private String tableName;

    /**
     * 属性名称
     */
    private String fieldName;

    /**
     * 属性编辑权限（默认是只读）
     */
    private ProcessFormPropertiesEditPermTypeEnum type = ProcessFormPropertiesEditPermTypeEnum.READONLY;
}
