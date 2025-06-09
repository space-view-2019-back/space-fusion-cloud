package com.ht.cloud.model.dto.exam;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.ht.cloud.enums.ExamQuestionBankDifficultyLevelEnum;
import com.ht.cloud.enums.ExamQuestionBankStatusEnum;
import com.ht.cloud.enums.ExamQuestionTypeEnum;
import com.ht.cloud.model.entity.BExamQuestion;
import com.ht.cloud.model.entity.BExamQuestionBank;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 * 添加考试题库
 * </p>
 *
 * @author Wh
 * @since 2025-06-06
 */
@Data
@NoArgsConstructor
public class SaveExamQuestionDTO {

    /**
     * 主键id
     */
    private Long id;

    /**
     * 关联题库
     */
    @NotNull(message = "题库不能为空！")
    private Long bankId;

    /**
     * 问题标题
     */
    @NotBlank(message = "问题标题不能为空！")
    @Size(max = 2000, message = "标题长度不能超过2000字！")
    private String title;

    /**
     * 问题类型 1-单选 2-多选 3-判断 4-填空
     */
    @NotNull(message = "问题类型不能为空！")
    private ExamQuestionTypeEnum type;

    /**
     * 选项
     */
    private List<SaveExamQuestionOptionDTO> optionList;

    /**
     * 答案
     */
    private SaveExamQuestionAnswerDTO answerDTO;

    /**
     * 答案解析
     */
    private String analysis;


    public BExamQuestion transEty() {
        BExamQuestion bExamQuestion= new BExamQuestion();
        bExamQuestion.setBankId(bankId);
        bExamQuestion.setTitle(title);
        bExamQuestion.setType(type);
        bExamQuestion.setOptions(JacksonUtil.toJsonString(optionList));
        bExamQuestion.setAnalysis(analysis);
        bExamQuestion.setCreateTime(LocalDateTime.now());
        bExamQuestion.setCreateUserId(SpaceFusionStpUtil.getLoginId());
        bExamQuestion.setUpdateTime(LocalDateTime.now());
        bExamQuestion.setUpdateUserId(SpaceFusionStpUtil.getLoginId());
        bExamQuestion.setAnswer(makeAnswer());
        return bExamQuestion;
    }

    public BExamQuestion transUpdateEty() {
        BExamQuestion bExamQuestion= new BExamQuestion();
        bExamQuestion.setId(id);
        bExamQuestion.setBankId(bankId);
        bExamQuestion.setTitle(title);
        bExamQuestion.setType(type);
        bExamQuestion.setOptions(JacksonUtil.toJsonString(optionList));
        bExamQuestion.setAnalysis(analysis);
        bExamQuestion.setUpdateTime(LocalDateTime.now());
        bExamQuestion.setUpdateUserId(SpaceFusionStpUtil.getLoginId());
        bExamQuestion.setAnswer(makeAnswer());
        return bExamQuestion;
    }

    private String makeAnswer() {
        switch (type) {
            case SINGLE_CHOICE:
                return JacksonUtil.toJsonString(answerDTO.getSingleChoiceAnswer());
            case MULTIPLE_CHOICE:
                return JacksonUtil.toJsonString(answerDTO.getMultipleChoiceAnswer());
            case JUDGMENT:
                return JacksonUtil.toJsonString(answerDTO.getJudgmentAnswer());
            case FILL_BLANK:
                return JacksonUtil.toJsonString(answerDTO.getFillBlankAnswer());
            case ESSAY:
                return answerDTO.getEssayAnswer().getAnswer();
        }
        throw new InvalidParamException("题型错误！");
    }
}
