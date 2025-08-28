package com.ht.cloud.model.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class HyPlanAppNotifyDTO {


    private String provider;

    @NotNull(message = "资源申请ID")
    private Long applicationId;

    /**
     * 描述
     */
    private String description;

    /**
     * true-资源申请成功
     * false-资源申请失败
     */
    @NotNull(message = "资源申请状态")
    private Boolean status;

}
