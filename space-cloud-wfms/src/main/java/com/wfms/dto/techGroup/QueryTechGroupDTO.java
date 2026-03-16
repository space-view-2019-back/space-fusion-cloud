package com.wfms.dto.techGroup;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.wfms.entity.BTechGroup;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class QueryTechGroupDTO extends Page<BTechGroup> {

    private static final long serialVersionUID = 1L;

    /**
     * 专业组名称（模糊搜索）
     */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String techGroup;
}
