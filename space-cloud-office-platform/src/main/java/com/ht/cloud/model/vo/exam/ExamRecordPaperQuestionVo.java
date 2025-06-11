package com.ht.cloud.model.vo.exam;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.ht.cloud.enums.ExamQuestionTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * <p>
 * 试卷表 (独立实体)
 * </p>
 *
 * @author Wh
 * @since 2025-06-06
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExamRecordPaperQuestionVo {

    /**
     * 主键id
     */
    private Long id;

    /**
     * 试卷id
     */
    private Long paperId;


    /**
     * 冗余存储题目标题
     */
    private String title;

    /**
     * 冗余存储题目类型
     */
    private ExamQuestionTypeEnum type;

    /**
     * 冗余存储题目选项
     */
    private String options;


    /**
     * 题目分值
     */
    private BigDecimal score;

}
