package com.sf.quality.model.vo.stat;

import lombok.Data;

@Data
public class QualityConfirmOnlineModelStatVO {

    /**
     * 流程策划名称
     */
    private String processPlanName;

    /**
     * 执行标题
     */
    private String executionTitle;

    /**
     * 目标表单数量
     */
    private Long targetTableCount;
}
