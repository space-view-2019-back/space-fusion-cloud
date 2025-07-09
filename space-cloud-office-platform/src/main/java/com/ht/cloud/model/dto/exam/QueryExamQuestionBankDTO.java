package com.ht.cloud.model.dto.exam;

import cn.hutool.core.date.DatePattern;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.enums.MeetingStatusShowEnum;
import com.ht.cloud.model.vo.exam.ExamQuestionBankPageVo;
import com.ht.cloud.model.vo.meeting.MeetingRoomVo;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class QueryExamQuestionBankDTO extends Page<Object> {

    /**
     * 关键字
     */
    private String keywords;

    /**
     * 题库分类id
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
