package com.ht.cloud.utils;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.Set;

@Slf4j
public class ExamAnswerUtil {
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
}
