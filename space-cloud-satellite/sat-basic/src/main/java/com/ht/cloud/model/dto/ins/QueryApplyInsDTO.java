package com.ht.cloud.model.dto.ins;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ht.cloud.model.entity.BInstruction;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
public class QueryApplyInsDTO extends Page<BInstruction> {

    @JsonIgnore
    private List<Long> satelliteIdList;

    @JsonIgnore
    private String loginIdStr;

    public void setLoginIdStr(Long loginId) {
        this.loginIdStr = loginId.toString();
    }
}
