package com.wfms.dto.userTechGroup;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.wfms.entity.BUserTechGroup;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class QueryUserTechGroupDTO extends Page<BUserTechGroup> {

    private static final long serialVersionUID = 1L;

    /**
     * 用户ID
     */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long userId;

    /**
     * 专业组ID
     */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long techGroupId;
}
