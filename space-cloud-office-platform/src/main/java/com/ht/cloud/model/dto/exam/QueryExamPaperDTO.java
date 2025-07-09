package com.ht.cloud.model.dto.exam;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.enums.ExamPaperTypeEnum;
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
public class QueryExamPaperDTO extends Page<Object> {

    /**
     * 关键字
     */
    private String keywords;

    /**
     * 试卷类型
     */
    private ExamPaperTypeEnum type;

    /**
     * 只看我发布的
     */
    private Boolean whetherMyCreate = false;

    /**
     * 当前用户id
     */
    private Long currentUserId;
}
