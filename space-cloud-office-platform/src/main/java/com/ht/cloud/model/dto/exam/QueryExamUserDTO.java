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
public class QueryExamUserDTO extends Page<Object> {

    /**
     * 考试任务id
     */
    private Long examTaskId;

    /**
     * 关键字
     */
    private String keywords;


    /**
     * 用户idList 前端不传
     */
    private List<Long> userIdList;

}
