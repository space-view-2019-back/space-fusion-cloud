package com.ht.cloud.model.dto.rule;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.ht.cloud.model.entity.BWatchRule;
import com.ht.cloud.model.vo.QueryWatchVo;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class QueryJudeRuleDTO extends Page<QueryWatchVo> {

    private static final long serialVersionUID = 1L;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Integer type;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @NotNull(message = "卫星ID必传")
    private Long satelliteId;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String queryInfo;

}
