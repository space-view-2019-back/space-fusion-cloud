package com.ht.cloud.model.vo;

import cn.hutool.core.date.LocalDateTimeUtil;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ht.cloud.model.bo.ais.AisExtractResult;
import com.ht.cloud.model.enums.AisPushTotalEnum;
import com.sf.core.utils.JacksonUtil;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
public class AisPushTotalVo {

    /**
     * AIS总数量
     */
    private Integer aisTotal;

    /**
     * 推送数量
     */
    private Integer pushTotal;

    /**
     * 推送数量
     */
    private String pushTime;

    @JsonIgnore
    private String aisTotalInfo;

    @JsonIgnore
    private LocalDateTime calcTime;

    @JsonIgnore
    private Long historyId;

    @JsonIgnore
    private Long satelliteId;

    public AisPushTotalVo(LocalDateTime calcTime) {
        this.calcTime = calcTime;
        this.aisTotal = 0;
        this.pushTotal = 0;
    }

    public static AisPushTotalVo makeTotal(LocalDateTime calcTime, AisPushTotalEnum totalType) {
        AisPushTotalVo pushTotalVo = new AisPushTotalVo(calcTime);
        pushTotalVo.setPushTime(LocalDateTimeUtil.format(calcTime, totalType.getPattern()));
        return pushTotalVo;
    }

    public void addTotal(AisPushTotalVo addVo) {
        AisExtractResult extractResult = JacksonUtil.parseObject(addVo.getAisTotalInfo(), AisExtractResult.class);
        this.aisTotal += extractResult.getAisTotal().get();
        this.pushTotal += addVo.getPushTotal();
    }
}
