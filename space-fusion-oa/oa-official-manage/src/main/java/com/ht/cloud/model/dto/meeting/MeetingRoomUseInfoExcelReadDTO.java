package com.ht.cloud.model.dto.meeting;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.annotation.TableField;
import com.sf.core.model.bo.CommonResponse;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Objects;

@Data
@NoArgsConstructor
public class MeetingRoomUseInfoExcelReadDTO {

    @TableField("会议日期")
    private String meetingDate;

    /**
     * 时间段
     */
    @TableField("会议时间")
    private String meetingTime;

    @TableField("会议主题")
    private String meetingSubject;

    @TableField("会议室")
    private String meetingRoom;

    @TableField("是否无纸化会议")
    private Boolean paperless;

    @TableField("会议预订人")
    private String booker;

    @TableField("外部主持人")
    private String externalHost;

    @TableField("主持人")
    private String host;

    @TableField("外部参会人")
    private String externalParticipants;

    @TableField("参会人员")
    private String participants;

    @TableField("是否涉密会")
    private Boolean confidential;

    @TableField("是否视频会议")
    private Boolean videoConference;

    @TableField("是否报批")
    private Boolean approved;

    @TableField("会议议题")
    private String topic;

    // 检查字段
    public void checkParamsWithRow(int rowNumber) {
        // 字符串类型校验
        if (StrUtil.isBlank(meetingDate)) {
            throw new RuntimeException("第" + rowNumber + "行：会议日期不能为空");
        }
        if (StrUtil.isBlank(meetingTime)) {
            throw new RuntimeException("第" + rowNumber + "行：会议时间段不能为空");
        }
        if (StrUtil.isBlank(meetingSubject)) {
            throw new RuntimeException("第" + rowNumber + "行：会议主题不能为空");
        }
        if (StrUtil.isBlank(meetingRoom)) {
            throw new RuntimeException("第" + rowNumber + "行：会议室不能为空");
        }
        if (StrUtil.isBlank(booker)) {
            throw new RuntimeException("第" + rowNumber + "行：会议预订人不能为空");
        }
        if (StrUtil.isBlank(host)) {
            throw new RuntimeException("第" + rowNumber + "行：主持人不能为空");
        }
        if (StrUtil.isBlank(participants)) {
            throw new RuntimeException("第" + rowNumber + "行：参会人员不能为空");
        }
        if (StrUtil.isBlank(topic)) {
            throw new RuntimeException("第" + rowNumber + "行：会议议题不能为空");
        }

        // Boolean类型校验
        if (Objects.isNull(paperless)) {
            throw new RuntimeException("第" + rowNumber + "行：是否无纸化会议必须填写（是/否）");
        }
        if (Objects.isNull(confidential)) {
            throw new RuntimeException("第" + rowNumber + "行：是否涉密会必须填写（是/否）");
        }
        if (Objects.isNull(videoConference)) {
            throw new RuntimeException("第" + rowNumber + "行：是否视频会议必须填写（是/否）");
        }
        if (Objects.isNull(approved)) {
            throw new RuntimeException("第" + rowNumber + "行：是否报批必须填写（是/否）");
        }

        // 组合校验
        if (StrUtil.isAllBlank(externalHost, externalParticipants)) {
            throw new RuntimeException("第" + rowNumber + "行：外部主持人和外部参会人至少填写一项");
        }
    }




}
