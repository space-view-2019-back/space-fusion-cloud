package com.ht.cloud.model.dto.ins;

import com.ht.cloud.model.enums.ApplyStatus;
import com.ht.cloud.model.enums.InstructionTypeEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class QueryInsDTO {

    /**
     * 分组ID
     */
    private List<Long> groupIdList;

    /**
     * 状态
     */
    private ApplyStatus status;

    /**
     * 类型
     */
    private InstructionTypeEnum type;

    /**
     * 卫星ID
     */
    @NotNull
    private Long satelliteId;

    private String insData;


    private boolean showDetail = false;
    private boolean count = false;

    /**
     * 登录用户
     */
    private Long loginId;
    private String loginIdStr;


    public void setLoginId(Long loginId) {
        this.loginId = loginId;
        this.loginIdStr = loginId.toString();
    }
}
