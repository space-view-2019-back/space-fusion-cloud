package com.ht.cloud.model.dto.ins;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class OperateInsDTO {

    /**
     * 分组ID
     */
    @NotEmpty(message = "指令ID必填")
    private List<Long> insList;

//    @NotNull(message = "指令状态必填")
//    private ApplyStatus status;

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
