package com.ht.cloud.model.vo.meeting;

import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@NoArgsConstructor
public class MeetingAudioVo{


    /**
     * 时间序号
     */
    private Integer tIdx;

    /**
     * 时间
     */
    private String time;

    /**
     * 用户
     */
    private String name;

    /**
     * 内容
     */
    private String content;


    /**
     * 序号
     */
    private Long seq;

    public MeetingAudioVo(Long seq, String time, String name, String content) {
        this.seq = seq;
        this.time = time;
        this.name = name;
        this.content = content;
        this.tIdx = Integer.parseInt(time.replaceAll(":","").replaceAll("\\.",""));
    }
}
