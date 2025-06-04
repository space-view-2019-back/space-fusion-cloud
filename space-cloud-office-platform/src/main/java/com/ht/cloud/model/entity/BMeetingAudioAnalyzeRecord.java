package com.ht.cloud.model.entity;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 *
 * </p>
 *
 * @author Wh
 * @since 2025-05-29
 */
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("b_meeting_audio_analyze_record")
public class BMeetingAudioAnalyzeRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 说话人
     */
    private String speaker;

    /**
     * 时间原文 [hh:mm:ss]
     */
    private String time;

    /**
     * 时间序号
     */
    private Integer timeIdx;

    /**
     * 时间AI [m:s]
     */
    private String aiTime;

    /**
     * 内容
     */
    private String content;

    /**
     * 创建时间
     */
    private LocalDateTime createAt;

    /**
     * 更新时间
     */
    private LocalDateTime updateAt;

    /**
     * 音频ID
     */
    private Long audioId;

    public BMeetingAudioAnalyzeRecord(String speaker, String time, String content, Long audioId) {
        this.id = IdUtil.getSnowflakeNextId();
        this.createAt = LocalDateTime.now();
        this.speaker = speaker;
        this.time = time;
        this.content = content;
        this.audioId = audioId;
    }
}
