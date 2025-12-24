package com.sf.quality.model.vo.stat;

import lombok.Data;

import java.util.List;

@Data
public class QualityConfirmOnlineModelStatMainVO {

    /**
     * 线上型号情况统计列表
     */
    List<QualityConfirmOnlineModelStatVO> voList;

    /**
     * 目标表单总数量
     */
    private Long totalTableCount = 0L;
}
