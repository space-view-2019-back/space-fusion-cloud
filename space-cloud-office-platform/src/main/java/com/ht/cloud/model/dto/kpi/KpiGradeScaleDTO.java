package com.ht.cloud.model.dto.kpi;

import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.JacksonUtil;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * KPI考核等级标准
 */
@Slf4j
@Data
public class KpiGradeScaleDTO {

    /**
     * 等级名称
     */
    private String gradeName;

    /**
     * 最小分数
     */
    private BigDecimal minScore;

    /**
     * 最大分数
     */
    private BigDecimal maxScore;

    /**
     * 考试等级说明
     */
    private String description;

    /**
     * 判断给定分数是否在当前等级范围内
     * @param score 学生得分
     * @return 如果分数在当前等级范围内则返回true，否则返回false
     */
    public boolean isInRange(BigDecimal score) {
        // 左闭右开
        return (score.compareTo(minScore) >= 0 && score.compareTo(maxScore) < 0);
    }


    /**
     * 工具类：根据分数获取对应的评级
     * @param gradeScales 所有评级标准列表
     * @param score 学生得分
     * @return 对应的评级，如果没有匹配的评级则返回null
     */
    public static KpiGradeScaleDTO getGradeByScore(List<KpiGradeScaleDTO> gradeScales, BigDecimal score) {
        if (gradeScales == null || score == null) {
            log.error("getGradeByScore参数错误：gradeScales={}, score={}", gradeScales, score);
            return null;
        }
        List<KpiGradeScaleDTO> sortedList = new ArrayList<>(gradeScales);
        sortedList.sort(Comparator.comparing(KpiGradeScaleDTO::getMinScore).reversed());
        // 获取最高分限制
        BigDecimal maxLimit = sortedList.get(0).getMaxScore();
        if (score.compareTo(maxLimit) >= 0) {
            // 分数超过最高限制，给予最高等级(A级)
            return sortedList.get(0);
        }
        return sortedList.stream()
                .filter(grade -> grade.isInRange(score))
                .findFirst()
                .orElse(null);
    }

    /**
     * 工具类：反序列化JSON并根据分数获取评级
     * @param json JSON字符串
     * @param score 学生得分
     * @return 对应的评级名称，如果没有匹配或发生错误则返回"未知"
     */
    public static String getGradeNameByScore(String json, BigDecimal score) {
        try {
            List<KpiGradeScaleDTO> gradeScales = JacksonUtil.jsonToList(json, KpiGradeScaleDTO.class);
            KpiGradeScaleDTO grade = getGradeByScore(gradeScales, score);
            if(Objects.isNull(grade)){
                throw new InvalidParamException("没有匹配的评级");
            }
            return grade.getGradeName();
        } catch (Exception e) {
            log.error("匹配评级异常！！！", e);
            throw new InvalidParamException("匹配评级异常，请联系管理员！！！");
        }
    }


    // 校验区间是否连续
    public static void validateGradeScales(List<KpiGradeScaleDTO> scales) {
        if (scales == null || scales.isEmpty()) return;

        // 检查区间连续性
        scales.sort(Comparator.comparing(KpiGradeScaleDTO::getMinScore).reversed());

        for (int i = 0; i < scales.size() - 1; i++) {
            BigDecimal currentMax = scales.get(i).getMaxScore();
            BigDecimal nextMin = scales.get(i + 1).getMinScore();

            if (currentMax.compareTo(nextMin) < 0) {
                throw new InvalidParamException("评级区间不连续: "
                        + scales.get(i).getGradeName() + "(" + currentMax + ")"
                        + " 与 "
                        + scales.get(i+1).getGradeName() + "(" + nextMin + ")");
            }
        }
    }

    /**
     * 反序列化json，并且判断传入的等级字符串是否在json的gradeName中
     */
    public static boolean hadGradeNameInRange(String json, String gradeName) {
        try {
            List<KpiGradeScaleDTO> gradeScales = JacksonUtil.jsonToList(json, KpiGradeScaleDTO.class);
            for (KpiGradeScaleDTO grade : gradeScales) {
                if (grade.getGradeName().equals(gradeName)) {
                    return true;
                }
            }
            return false;
        } catch (Exception e) {
            log.error("反序列化json异常", e);
            throw new InvalidParamException("反序列化json异常");
        }
    }
}
