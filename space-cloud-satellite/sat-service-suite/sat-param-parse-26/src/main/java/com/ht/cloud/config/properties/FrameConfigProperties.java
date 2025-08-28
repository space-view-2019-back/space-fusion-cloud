package com.ht.cloud.config.properties;

import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Getter
@Setter
public class FrameConfigProperties {

    /**
     * 帧同步
     */
    private FrameProperties sync;

    /**
     * 识别码
     */
    private FrameProperties mark;

    /**
     * 固定遥测区
     */
    private FrameProperties regular;

    /**
     * 帧计数
     */
    private FrameProperties count;

    /**
     * 主导头
     */
    private FrameProperties header;

    /**
     * 数据域
     */
    private FrameProperties data;

    /**
     * 差错控制欲
     */
    private FrameProperties calc;

    /**
     * 签名序列
     */
    private FrameProperties sign;

}
