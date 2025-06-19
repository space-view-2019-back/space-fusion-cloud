package com.ht.cloud.model.dto.exam;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.List;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class QueryExamAnswerRecordSortDTO extends Page<Object> {

    /**
     * 记录id
     */
    private Long recordId;

    /**
     * 记录id List
     */
    private List<Long> recordIdList;

}
