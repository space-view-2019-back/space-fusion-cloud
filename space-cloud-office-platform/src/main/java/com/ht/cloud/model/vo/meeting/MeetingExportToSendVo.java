package com.ht.cloud.model.vo.meeting;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ht.cloud.constant.DateMappedConstant;
import com.ht.cloud.model.entity.BMeeting;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Objects;

/**
 * 我的会议，会议分页列表
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MeetingExportToSendVo{


    /**
     * 会议开始时间
     */
    @JsonIgnore
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime startTime;

    /**
     * 会议结束时间
     */
    @JsonIgnore
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime endTime;


    /**
     * 会议主题
     */
    private String subject;

    /**
     * 主持人user_id
     */
    @JsonIgnore
    private Long hostUserId;

    /**
     * 参会人user_ids
     */
    @JsonIgnore
    private String meetingJoinUserIds;

    /**
     * 承办部门id
     */
    @JsonIgnore
    private Long chargeDeptId;

    /**
     * 创建人
     */
    @JsonIgnore
    private Long createUserId;

    /**
     * 备注
     */
    private String remark;

    /**
     * 地点
     */
    private String meetingRoomName;

    /**
     * 是否内网视频会议
     */
    @JsonIgnore
    private Boolean whetherVideo;

    /**
     * 是否涉密会议
     */
    @JsonIgnore
    private Boolean whetherInSecret;

    // 以下是需要转换的

    /**
     * 日期
     */
    private String dateStr;

    /**
     * 周几
     */
    private String weekStr;

    /**
     * 时间段
     */
    private String timeStr;


    /**
     * 主持人名称
     */
    private String hostUserName;


    /**
     * 参加人员
     */
    private String meetingJoinUserIdNames;

    /**
     * 承办部门名称
     */
    private String chargeDeptName;

    /**
     * 承办部门名称旁边的联系人
     */
    private String createUserName;


    /**
     * 如果是涉密会议subject后面加上（三角号），如果是视频会议subject后面加上（星星）
     */
    public void convertSubject() {
        if (Objects.nonNull(this.whetherInSecret) && this.whetherInSecret) {
            this.subject = this.subject + "（" + "▲" + "）";
        }
        if (Objects.nonNull(this.whetherVideo) && this.whetherVideo) {
            this.subject = this.subject + "（" + "★"+ "）";
        }
    }

    public  MeetingExportToExcelVo transExcelVo(){
        return  new MeetingExportToExcelVo(this.dateStr,this.weekStr,this.timeStr,this.meetingRoomName,this.hostUserName,this.subject,this.meetingJoinUserIdNames,this.chargeDeptName,this.createUserName,this.remark);
    }

    /**
     * 转换时间方法
     */
    public void convertTime() {
        // 转换
        String[] result = convertToTableFields(this.startTime, this.endTime);
        this.dateStr = result[0];
        this.weekStr = result[1];
        this.timeStr = result[2];
    }


    public static String[] convertToTableFields(LocalDateTime start, LocalDateTime end) {
        // 1. 日期范围
        String dateRange = formatDateRange(start, end);

        // 2. 星期（取开始日期的星期）
        String weekDay = DateMappedConstant.DAY_OF_WEEK_MAP.get(start.getDayOfWeek());

        // 3. 持续时间
        String duration = calculateDuration(start, end);

        return new String[]{dateRange, weekDay, duration};
    }

    private static String formatDateRange(LocalDateTime start, LocalDateTime end) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("M/d");
        boolean isSameDay = start.toLocalDate().equals(end.toLocalDate());
        if (isSameDay) {
            return start.format(formatter);
        } else {
            return start.format(formatter) + "—" + end.format(formatter);
        }
    }

    private static String calculateDuration(LocalDateTime start, LocalDateTime end) {
        LocalDate startDate = start.toLocalDate();
        LocalDate endDate = end.toLocalDate();

        // 同一天：显示具体时间段（如 8:30-11:30）
        if (startDate.equals(endDate)) {
            DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("H:mm");
            return start.format(timeFormatter) + "-" + end.format(timeFormatter);
        }

        // 跨天：计算持续时间
        long days = ChronoUnit.DAYS.between(startDate, endDate);
        Period period = Period.between(startDate, endDate);

        if (period.getMonths() >= 1) {
            // 跨月显示月数（如 2个月）
            return period.getMonths() + "个月";
        } else if (days % 7 == 0) {
            // 整周显示周数（如 3周）
            return "为期" + (days / 7) + "周";
        } else {
            // 其他按天数显示（如 5天）
            return days + "天";
        }
    }
}
