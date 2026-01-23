package com.ht.cloud.model.dto.kpi;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ReUtil;
import com.baomidou.mybatisplus.annotation.TableField;
import com.ht.cloud.model.entity.BKpiImportRecord;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * KPI导入记录Excel读取DTO
 *
 * @author Wh
 * @since 2026-01-22
 */
@Data
@NoArgsConstructor
public class KpiImportRecordExcelReadDTO {

    @TableField("考核名称")
    private String planName;

    @TableField("考核人")
    private String examUserName;

    @TableField("考核期")
    private String period;

    @TableField("等级")
    private String level;

    /**
     * 转换为实体对象
     *
     * @param userNameToIdMap 用户名到用户信息的映射
     * @param importUserId 导入人用户ID
     * @param examStartDate 考核起始日期
     * @param examEndDate 考核结束日期
     * @return 实体对象
     */
    public BKpiImportRecord transEntity(Map<String, UserBasicInfoVo> userNameToIdMap, Long importUserId, 
                                       LocalDate examStartDate, LocalDate examEndDate) {
        BKpiImportRecord entity = new BKpiImportRecord();
        entity.setId(IdUtil.getSnowflakeNextId());
        entity.setPlanName(this.planName);
        entity.setPeriod(this.period);
        entity.setLevel(this.level);
        entity.setImportUserId(importUserId);
        entity.setCreateBy(importUserId);
        entity.setCreateAt(LocalDateTime.now());

        // 设置被考核人ID
        UserBasicInfoVo userInfo = userNameToIdMap.get(this.examUserName);
        if (userInfo != null) {
            entity.setExamUserId(userInfo.getId());
        }

        // 设置日期
        entity.setExamStartDate(examStartDate);
        entity.setExamEndDate(examEndDate);
        entity.setCommentStartDate(examStartDate);
        entity.setCommentEndDate(examEndDate);

        return entity;
    }

    /**
     * 从考核期中解析年份，如果解析失败返回 null
     * 
     * @param period 考核期，如"2025全年度"、"2025年度"
     * @return 年份，解析失败返回 null
     */
    public static Integer parseYearFromPeriod(String period) {
        if (period == null || period.trim().isEmpty()) {
            return null;
        }

        // 使用正则表达式提取年份（4位数字）
        String yearStr = ReUtil.getGroup1("(\\d{4})", period);
        if (yearStr != null) {
            try {
                return Integer.parseInt(yearStr);
            } catch (Exception e) {
                return null;
            }
        }
        return null;
    }
}
