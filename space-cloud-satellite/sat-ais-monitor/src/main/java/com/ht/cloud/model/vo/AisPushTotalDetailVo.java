package com.ht.cloud.model.vo;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.util.ObjectUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.enums.AisPushStatusEnum;
import com.ht.cloud.utils.AisExtractUtil;
import com.sf.core.utils.JacksonUtil;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

@Data

public class AisPushTotalDetailVo {

    /**
     * 卫星
     */
    private String sateName;

    /**
     * 推送数量
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime pushTime;

    /**
     * 推送开始索引
     */
    private Integer pushStartIdx;

    /**
     * 推送结束索引
     */
    private Integer pushEndIdx;

    /**
     * 推送状态
     */
    private AisPushStatusEnum pushStatus;

    /**
     * 推送数量
     */
    private Integer pushCount;

    /**
     * 推送消息详情
     */
    private String pushDetail;

    /**
     * 推送描述
     */
    private String pushDesc;

    private Map<Integer, AtomicInteger> msgTotalMap;

    public void initMsgTotal() {
        msgTotalMap = ObjectUtil.isNotNull(pushDetail) ? JacksonUtil.jsonToMap(pushDetail, Integer.class, AtomicInteger.class) : AisExtractUtil.transCxwAisTotalMap();
    }

}
