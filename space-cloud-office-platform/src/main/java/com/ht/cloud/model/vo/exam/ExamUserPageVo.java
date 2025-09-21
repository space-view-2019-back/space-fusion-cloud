package com.ht.cloud.model.vo.exam;

import com.ht.cloud.model.entity.RExamTaskJoinUser;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 查看考试人员列表vo
 */
@Data
public class ExamUserPageVo extends RExamTaskJoinUser {


    /**
     * 用户名称
     */
    private String nickname;


    /**
     * 部门ID
     */
    private Long deptId;


    /**
     * 考试名称
     */
    private String taskTitle;

    /**
     * 试卷总分
     */
    private BigDecimal totalScore;

    /**
     * 成绩
     */
    private BigDecimal score = BigDecimal.ZERO;

    /**
     * 合格分数
     */
    private BigDecimal passScore = BigDecimal.ZERO;


    /**
     * 用时
     */
    private Integer duration = 0;

    /**
     * 是否及格
     */
    private Boolean whetherPass = false;

    /**
     * 开始答题时间
     */
    private LocalDateTime startTime;

    /**
     * 提交答题试卷时间
     */
    private LocalDateTime submitTime;

    /**
     * 补考次数
     */
    private Long repeatExamCount = 0L;

    /**
     * 考试次数
     */
    private Long examCount = 0L;

}
