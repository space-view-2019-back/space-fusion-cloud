package com.ht.cloud.model.dto.rule;

import com.ht.cloud.model.dto.QuerySatelliteDTO;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class OperateRuleDTO extends QuerySatelliteDTO {

    /**
     * 分组ID
     */
    @NotEmpty(message = "ID列表必填")
    private List<Long> versionIdList;

    @NotNull(message = "是否同意必填")
    private Boolean success;

    private Long loginId;

    private String loginIdStr;

    /**
     * 描述
     */
    private String description;

    public void setLoginId(Long loginId) {
        this.loginId = loginId;
        this.loginIdStr = loginId.toString();
    }

    private Integer beforeStatus;
}
