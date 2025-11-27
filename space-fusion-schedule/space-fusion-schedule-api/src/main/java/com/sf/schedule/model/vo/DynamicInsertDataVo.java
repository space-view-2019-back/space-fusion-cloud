package com.sf.schedule.model.vo;

import lombok.Data;

@Data
public class DynamicInsertDataVo {
    /**
     * 主表id
     */
    private Long mainId;

    /**
     * 是否开启了流程
     */
    private Boolean whetherStartProcess = true;
}
