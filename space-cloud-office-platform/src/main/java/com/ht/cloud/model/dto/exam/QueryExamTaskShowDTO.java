package com.ht.cloud.model.dto.exam;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.enums.ExamTaskStatusEnum;
import com.ht.cloud.enums.ExamTaskTypeEnum;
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
public class QueryExamTaskShowDTO extends Page<Object> {

    /**
     * 关键字
     */
    private String keywords;

    /**
     * 考试分类id
     */
    private Long categoryId;


    /**
     * 当前用户id
     */
    private Long currentUserId;

    /**
     * 考试类型
     */
    private ExamTaskTypeEnum type;

    /**
     * 考试状态
     */
    private ExamTaskStatusEnum status;
}
