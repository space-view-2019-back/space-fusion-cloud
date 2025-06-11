package com.ht.cloud.utils;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.ht.cloud.enums.ExamQuestionTypeEnum;
import com.ht.cloud.model.dto.exam.SaveExamQuestionAnswerDTO;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.JacksonUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

@Slf4j
public class ExamAnswerUtil {


    /**
     * 比对总入口
     */
    public static boolean checkAnswer(ExamQuestionTypeEnum type, String correctAnswer, String userAnswer) {
        switch (type) {
            case SINGLE_CHOICE:
                return checkSingleChoiceAnswer(correctAnswer, userAnswer);
            case MULTIPLE_CHOICE:
                return checkMultipleChoiceAnswer(correctAnswer, userAnswer);
            case JUDGMENT:
                return checkJudgmentAnswer(correctAnswer, userAnswer);
            case FILL_BLANK:
                return checkFillBlankAnswer(correctAnswer, userAnswer);
            case ESSAY:
                throw new InvalidParamException("暂不支持的题型！");
        }
        return false;
    }

    /**
     * 比对单选题答案
     */
    private static boolean checkSingleChoiceAnswer(String correctAnswer, String userAnswer) {
        try {
            // 直接比对字符串
            return correctAnswer.equals(userAnswer);
        } catch (Exception e) {
            log.error("单选题答案比对异常", e);
            return false;
        }
    }

    /**
     * 比对多选题答案
     */
    private static boolean checkMultipleChoiceAnswer(String correctAnswer, String userAnswer) {
        try {
            // 直接解析为JSONArray
            JSONArray correctArray = JSONArray.parseArray(correctAnswer);
            JSONArray userArray = JSONArray.parseArray(userAnswer);

            if (correctArray.size() != userArray.size()) {
                return false;
            }

            // 转为集合进行无序比对
            Set<String> correctSet = new HashSet<>();
            Set<String> userSet = new HashSet<>();

            for (int i = 0; i < correctArray.size(); i++) {
                correctSet.add(correctArray.getString(i));
            }

            for (int i = 0; i < userArray.size(); i++) {
                userSet.add(userArray.getString(i));
            }

            return correctSet.equals(userSet);
        } catch (Exception e) {
            log.error("多选题答案比对异常", e);
            return false;
        }
    }

    /**
     * 比对判断题答案
     */
    private static boolean checkJudgmentAnswer(String correctAnswer, String userAnswer) {
        try {
            // 直接比对字符串
            return correctAnswer.equals(userAnswer);
        } catch (Exception e) {
            log.error("判断题答案比对异常", e);
            return false;
        }
    }

    /**
     * 比对填空题答案
     */
    private static boolean checkFillBlankAnswer(String correctAnswer, String userAnswer) {
        try {
            // 直接解析为JSONArray
            JSONArray correctArray = JSONArray.parseArray(correctAnswer);
            JSONArray userArray = JSONArray.parseArray(userAnswer);

            if (correctArray.size() != userArray.size()) {
                return false;
            }

            // 按顺序比对每个空的答案
            for (int i = 0; i < correctArray.size(); i++) {
                String correct = correctArray.getString(i);
                String user = userArray.getString(i);
                if (!correct.equals(user)) {
                    return false;
                }
            }

            return true;
        } catch (Exception e) {
            log.error("填空题答案比对异常", e);
            return false;
        }
    }

    public static String makeAnswer(ExamQuestionTypeEnum type, SaveExamQuestionAnswerDTO answerDTO) {
        switch (type) {
            case SINGLE_CHOICE:
                if (Objects.isNull(answerDTO.getSingleChoiceAnswer())) {
                    throw new InvalidParamException("单选题答案不能为空1！");
                }
                if (StrUtil.isBlank(answerDTO.getSingleChoiceAnswer().getAnswer())) {
                    throw new InvalidParamException("单选题答案不能为空2！");
                }
                return answerDTO.getSingleChoiceAnswer().getAnswer();
            case MULTIPLE_CHOICE:
                if (Objects.isNull(answerDTO.getMultipleChoiceAnswer())) {
                    throw new InvalidParamException("多选题答案不能为空1！");
                }
                if (CollectionUtil.isEmpty(answerDTO.getMultipleChoiceAnswer().getAnswer())) {
                    throw new InvalidParamException("多选题答案不能为空2！");
                }
                return JacksonUtil.toJsonString(answerDTO.getMultipleChoiceAnswer().getAnswer());
            case JUDGMENT:
                if (Objects.isNull(answerDTO.getJudgmentAnswer())) {
                    throw new InvalidParamException("判断题答案不能为空1！");
                }
                if (StrUtil.isBlank(answerDTO.getJudgmentAnswer().getAnswer())) {
                    throw new InvalidParamException("判断题答案不能为空2！");
                }
                return answerDTO.getJudgmentAnswer().getAnswer();
            case FILL_BLANK:
                if (Objects.isNull(answerDTO.getFillBlankAnswer())) {
                    throw new InvalidParamException("填空题答案不能为空1！");
                }
                if (CollectionUtil.isEmpty(answerDTO.getFillBlankAnswer().getAnswer())) {
                    throw new InvalidParamException("填空题答案不能为空2！");
                }
                return JacksonUtil.toJsonString(answerDTO.getFillBlankAnswer().getAnswer());
            case ESSAY:
                if (Objects.isNull(answerDTO.getEssayAnswer())) {
                    throw new InvalidParamException("问答题答案不能为空1！");
                }
                if (StrUtil.isBlank(answerDTO.getEssayAnswer().getAnswer())) {
                    throw new InvalidParamException("问答题答案不能为空2！");
                }
                return answerDTO.getEssayAnswer().getAnswer();
        }
        throw new InvalidParamException("题型错误！");
    }
}
