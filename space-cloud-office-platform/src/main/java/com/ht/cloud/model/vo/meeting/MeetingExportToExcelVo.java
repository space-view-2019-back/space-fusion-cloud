package com.ht.cloud.model.vo.meeting;

import cn.hutool.core.date.DatePattern;
import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ht.cloud.constant.DateMappedConstant;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

/**
 * 会议记录导出
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MeetingExportToExcelVo {

    @TableField("时间")
    private String dateStr;

    @TableField("天")
    private String weekStr;

    @TableField("范")
    private String timeStr;

    @TableField("地点")
    private String meetingRoomName;

    @TableField("主持人")
    private String hostUserName;

    @TableField("会议主题（M ▲；视频 ★）")
    private String subject;

    @TableField("参加人员")
    private String meetingJoinUserIdNames;

    @TableField("承办部门")
    private String chargeDeptName;

    @TableField("联系人")
    private String createUserName;

    @TableField("备注")
    private String remark;

}
