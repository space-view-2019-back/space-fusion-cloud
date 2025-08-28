package com.ht.cloud.model.vo.param;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class Recommendation {

    /**
     * 算法
     */
    @JsonProperty("algorithm")
    private String algorithm;

    /**
     * 是否正常
     */
    @JsonProperty("is_normal")
    private boolean normal;

    /**
     * 原因
     */
    @JsonProperty("reason")
    private String reason;

}