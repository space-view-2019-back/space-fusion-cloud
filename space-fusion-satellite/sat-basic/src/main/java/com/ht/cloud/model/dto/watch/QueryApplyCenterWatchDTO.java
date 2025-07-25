package com.ht.cloud.model.dto.watch;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ht.cloud.model.entity.BWatchRule;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class QueryApplyCenterWatchDTO extends Page<BWatchRule> {

    @JsonIgnore
    private Long loginId;

    /**
     * 1 待处理
     * 2 已处理
     * 3 已发起
     */
    private Integer queryType;

    private String loginIdStr;

    public void setLoginId(Long loginId) {
        this.loginId = loginId;
        this.loginIdStr = loginId.toString();
    }
}
