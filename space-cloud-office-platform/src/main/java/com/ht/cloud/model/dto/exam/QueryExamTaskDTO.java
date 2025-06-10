package com.ht.cloud.model.dto.exam;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class QueryExamTaskDTO extends Page<Object> {

    /**
     * 关键字
     */
    private String keywords;

    /**
     * 考试分类id
     */
    private Long categoryId;

    /**
     * 只看我发布的
     */
    private Boolean whetherMyCreate = false;

    /**
     * 当前用户id
     */
    private Long currentUserId;
}
