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
            String correct = JSONObject.parseObject(correctAnswer).getString("answer");
            String user = JSONObject.parseObject(userAnswer).getString("answer");
            return correct.equals(user);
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
            JSONArray correctArray = JSONObject.parseObject(correctAnswer).getJSONArray("answer");
            JSONArray userArray = JSONObject.parseObject(userAnswer).getJSONArray("answer");

            if (correctArray.size() != userArray.size()) {
                return false;
            }

            // 将数组转换为集合进行比较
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
            Boolean correct = JSONObject.parseObject(correctAnswer).getBoolean("answer");
            Boolean user = JSONObject.parseObject(userAnswer).getBoolean("answer");
            return correct.equals(user);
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
            JSONArray correctArray = JSONObject.parseObject(correctAnswer).getJSONArray("answer");
            JSONArray userArray = JSONObject.parseObject(userAnswer).getJSONArray("answer");

            if (correctArray.size() != userArray.size()) {
                return false;
            }

            // 填空题按顺序比对每个空的答案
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
