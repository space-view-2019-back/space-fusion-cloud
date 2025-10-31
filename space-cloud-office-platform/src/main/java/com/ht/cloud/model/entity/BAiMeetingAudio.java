package com.ht.cloud.model.entity;

import cn.hutool.core.date.DatePattern;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.dto.meeting.extract.MeetingContentExtractDTO;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.FileUtil;
import com.sf.core.utils.StrUtil;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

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

    /**
     * 文本提取结束时间
     */
    private LocalDateTime aiExtractAt;

    /**
     * 文件主题
     */
    private String subject;

    /**
     * 会议记录ID
     */
    private Long meetingRecordId;


    @TableField(exist = false)
    private MeetingContentExtractDTO extractResultObj;

    /**
     * 创建人
     */
    @TableField(exist = false)
    private UserBasicInfoVo creatInfo;

    /**
     * 删除标记
     */
    @TableField(exist = false)
    private boolean delFlag;

    /**
     * 会议纪要MD
     */
    private String meetingSummaryMd;

    /**
     * 删除标记
     */
    @TableField(exist = false)
    private String meetingInfo;

    /**
     * 会议信息
     */
    @TableField(exist = false)
    private MeetingData meetingData;

    public BAiMeetingAudio(String fileName, String filePath,Long createBy,String meetingRecordId) {
        this.fileName = fileName;
        this.subject = FileUtil.getPrefix(fileName);
        this.filePath = filePath;
        this.createAt = LocalDateTime.now();
        this.createBy = createBy;
        if(StrUtil.isNotBlank(meetingRecordId)){
            try{
                this.meetingRecordId = Long.valueOf(meetingRecordId);
            }catch (Exception e){}
        }
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MeetingData{
        /**
         * 会议主题
         */
        private String title;

        /**
         * 会议时间
         */
        private String date;

        /**
         * 会议地点
         */
        private String location;

        /**
         * 主持人
         */
        private String hostUser;

        /**
         * 参会人员
         */
        private List<String> joinUserList;

    }
}
