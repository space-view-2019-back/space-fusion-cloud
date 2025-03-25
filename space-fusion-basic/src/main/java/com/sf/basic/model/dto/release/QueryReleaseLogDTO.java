package com.sf.basic.model.dto.release;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.sf.basic.model.entity.SReleaseLog;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class QueryReleaseLogDTO extends Page<SReleaseLog> {

    /**
     * 标题
     */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String title;

    /**
     * 内容
     */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String content;

}
