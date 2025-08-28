package com.ht.cloud.model.vo.frame;

import lombok.Data;


@Data
public class FrameTotalVo {

    /**
     * 总帧数
     */
    private Long totalCount = 0L;

    /**
     * 正确帧
     */
    private Long rightCount = 0L;

    /**
     * 异常帧
     */
    private Long errorCount = 0L;

}
