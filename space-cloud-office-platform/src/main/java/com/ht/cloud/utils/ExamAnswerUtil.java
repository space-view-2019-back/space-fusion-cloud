package com.ht.cloud.utils;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.ht.cloud.enums.ExamQuestionTypeEnum;
import com.ht.cloud.model.dto.exam.ExamAnswerEssayDTO;
import com.ht.cloud.model.dto.exam.ExamAnswerFillBlankDTO;
import com.ht.cloud.model.dto.exam.ExamAnswerJudgmentDTO;
import com.ht.cloud.model.dto.exam.ExamAnswerMultipleChoiceDTO;
import com.ht.cloud.model.dto.exam.ExamAnswerSingleChoiceDTO;
import com.ht.cloud.model.dto.exam.SaveExamQuestionAnswerDTO;
import com.ht.cloud.model.dto.exam.SaveExamQuestionOptionDTO;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.JacksonUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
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
    
    /**
     * 将答案字符串解析为SaveExamQuestionAnswerDTO对象
     * @param type 题目类型
     * @param answerStr 答案字符串
     * @return SaveExamQuestionAnswerDTO对象
     */
    public static SaveExamQuestionAnswerDTO parseAnswer(ExamQuestionTypeEnum type, String answerStr) {
        if (StrUtil.isBlank(answerStr)) {
            throw new InvalidParamException("答案不能为空！");
        }
        
        SaveExamQuestionAnswerDTO answerDTO = new SaveExamQuestionAnswerDTO();
        
        switch (type) {
            case SINGLE_CHOICE:
                ExamAnswerSingleChoiceDTO singleChoiceAnswer = new ExamAnswerSingleChoiceDTO();
                singleChoiceAnswer.setAnswer(answerStr);
                answerDTO.setSingleChoiceAnswer(singleChoiceAnswer);
                break;
            case MULTIPLE_CHOICE:
                ExamAnswerMultipleChoiceDTO multipleChoiceAnswer = new ExamAnswerMultipleChoiceDTO();
                try {
                    List<String> multipleChoiceList = JacksonUtil.parseObject(answerStr, List.class);
                    multipleChoiceAnswer.setAnswer(multipleChoiceList);
                    answerDTO.setMultipleChoiceAnswer(multipleChoiceAnswer);
                } catch (Exception e) {
                    log.error("多选题答案解析异常", e);
                    throw new InvalidParamException("多选题答案格式错误！");
                }
                break;
            case JUDGMENT:
                ExamAnswerJudgmentDTO judgmentAnswer = new ExamAnswerJudgmentDTO();
                judgmentAnswer.setAnswer(answerStr);
                answerDTO.setJudgmentAnswer(judgmentAnswer);
                break;
            case FILL_BLANK:
                ExamAnswerFillBlankDTO fillBlankAnswer = new ExamAnswerFillBlankDTO();
                try {
                    List<String> fillBlankList = JacksonUtil.parseObject(answerStr, List.class);
                    fillBlankAnswer.setAnswer(fillBlankList);
                    answerDTO.setFillBlankAnswer(fillBlankAnswer);
                } catch (Exception e) {
                    log.error("填空题答案解析异常", e);
                    throw new InvalidParamException("填空题答案格式错误！");
                }
                break;
            case ESSAY:
                ExamAnswerEssayDTO essayAnswer = new ExamAnswerEssayDTO();
                essayAnswer.setAnswer(answerStr);
                answerDTO.setEssayAnswer(essayAnswer);
                break;
            default:
                throw new InvalidParamException("不支持的题型！");
        }
        
        return answerDTO;
    }

    /**
     * 将选项字符串解析为SaveExamQuestionOptionDTO对象列表
     * @param type 题目类型
     * @param optionsStr 选项字符串(JSON格式)
     * @return SaveExamQuestionOptionDTO对象列表
     */
    public static List<SaveExamQuestionOptionDTO> parseOptions(ExamQuestionTypeEnum type, String optionsStr) {
        if (StrUtil.isBlank(optionsStr)) {
            throw new InvalidParamException("选项不能为空！");
        }
        
        // 校验题型是否支持选项
        if (type != ExamQuestionTypeEnum.SINGLE_CHOICE && 
            type != ExamQuestionTypeEnum.MULTIPLE_CHOICE && 
            type != ExamQuestionTypeEnum.JUDGMENT) {
            throw new InvalidParamException("该题型不支持选项解析！");
        }
        
        List<SaveExamQuestionOptionDTO> optionList = new ArrayList<>();
        
        try {
            // 使用Jackson解析JSON数组
            List<SaveExamQuestionOptionDTO> parsedList = JacksonUtil.jsonToList(optionsStr, SaveExamQuestionOptionDTO.class);
            if (CollectionUtil.isNotEmpty(parsedList)) {
                return parsedList;
            }
            
            // 如果上面解析失败，尝试使用Fastjson解析
            JSONArray jsonArray = JSONArray.parseArray(optionsStr);
            for (int i = 0; i < jsonArray.size(); i++) {
                JSONObject jsonObject = jsonArray.getJSONObject(i);
                SaveExamQuestionOptionDTO optionDTO = new SaveExamQuestionOptionDTO();
                optionDTO.setKey(jsonObject.getString("key"));
                optionDTO.setValue(jsonObject.getString("value"));
                optionList.add(optionDTO);
            }
            
            // 判断题至少需要2个选项（是/否）
            if (type == ExamQuestionTypeEnum.JUDGMENT && optionList.size() < 2) {
                throw new InvalidParamException("判断题选项至少需要2个！");
            }
            
            // 单选题和多选题至少需要2个选项
            if ((type == ExamQuestionTypeEnum.SINGLE_CHOICE || type == ExamQuestionTypeEnum.MULTIPLE_CHOICE) 
                && optionList.size() < 2) {
                throw new InvalidParamException("选择题选项至少需要2个！");
            }
            
            return optionList;
        } catch (Exception e) {
            log.error("选项解析异常", e);
            throw new InvalidParamException("选项格式错误！");
        }
    }
}
