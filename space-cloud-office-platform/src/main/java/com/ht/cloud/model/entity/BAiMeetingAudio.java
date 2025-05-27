package com.ht.cloud.model.entity;

import cn.hutool.core.date.DatePattern;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.dto.meeting.extract.MeetingContentExtractDTO;
import com.ht.cloud.model.dto.meeting.stream.AudioStreamNotifyDTO;
import com.ht.cloud.model.vo.meeting.MeetingExportToExcelVo;
import com.ht.cloud.utils.MeetingExtractUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

/**
 * <p>
 * 
 * </p>
 *
 * @author Wh
 * @since 2025-05-21
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@TableName("b_ai_meeting_audio")
public class BAiMeetingAudio implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 文件名
     */
    private String fileName;

    /**
     * 文件路径
     */
    private String filePath;

    /**
     * QW文件ID
     */
    private String qwFileId;

    /**
     * 录音处理后的文件路径
     */
    private String handleFilePath;


    /**
     * 录音处理后的AI专用文件路径
     */
    private String handleAiFilePath;

    /**
     * 创建时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime createAt;

    /**
     * 创建人
     */
    private Long createBy;

    /**
     * 更新时间
     */
    private LocalDateTime updateAt;

    /**
     * 更新人
     */
    private Long updateBy;

    /**
     * 录音结束时间
     */
    private LocalDateTime endAt;

    /**
     * 录音处理时间
     */
    private LocalDateTime handleAt;

    /**
     * 录音处理结束
     */
    private LocalDateTime handleEndAt;

    /**
     * 文本提取结果
     */
    private String extractResult;

    @TableField(exist = false)
    private MeetingContentExtractDTO extractResultObj;


    public BAiMeetingAudio(String fileName, String filePath,Long createBy) {
        this.fileName = fileName;
        this.filePath = filePath;
        this.createAt = LocalDateTime.now();
        this.createBy = createBy;
    }



}
