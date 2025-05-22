package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Data;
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
     * 语音转换后的文本路径
     */
    private String audioTransPath;


    /**
     * 创建时间
     */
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
     * 录音处理结果
     */
    private String handleResult;



    public BAiMeetingAudio(String fileName, String filePath,Long createBy) {
        this.fileName = fileName;
        this.filePath = filePath;
        this.createAt = LocalDateTime.now();
        this.createBy = createBy;
    }

}
