package com.sf.suite.util;

import cn.hutool.core.util.IdUtil;
import lombok.extern.slf4j.Slf4j;
import ws.schild.jave.Encoder;
import ws.schild.jave.EncoderException;
import ws.schild.jave.MultimediaObject;
import ws.schild.jave.encode.AudioAttributes;
import ws.schild.jave.encode.EncodingAttributes;
import ws.schild.jave.encode.VideoAttributes;
import ws.schild.jave.encode.enums.X264_PROFILE;
import ws.schild.jave.info.MultimediaInfo;
import ws.schild.jave.progress.EncoderProgressListener;

import java.io.File;

@Slf4j
public class VideoConverterUtil {

    /**
     * 将任意视频格式转换为 H.264 编码的 MP4 格式。
     *
     * @param source 源视频文件
     * @throws EncoderException 如果转码过程中发生错误
     */
    public static File convertToH264Mp4(File source) throws EncoderException {
        File target = new File(source.getParent(),  "T"+ IdUtil.getSnowflakeNextIdStr()+"_" + source.getName());

        // --- 1. 设置音频属性 ---
        AudioAttributes audio = new AudioAttributes();
        audio.setCodec("aac"); // 音频编码器，MP4 常用的音频编码是 aac
        audio.setBitRate(128000); // 音频比特率，例如 128 kbps
        audio.setChannels(2); // 双声道
        audio.setSamplingRate(44100); // 采样率

        // --- 2. 设置视频属性 ---
        VideoAttributes video = new VideoAttributes();
        video.setCodec("libx264"); // 视频编码器，H.264 的实现
        video.setX264Profile(X264_PROFILE.HIGH); // H.264 profile, HIGH 提供高质量
        // video.setBitRate(1000000); // 视频比特率，例如 1 Mbps。可以不设置，让ffmpeg自动决定
        // video.setFrameRate(25); // 视频帧率。可以不设置，保持与源文件一致
        // video.setSize(new VideoSize(1280, 720)); // 可以设置分辨率，不设置则保持源分辨率

        // --- 3. 设置编码属性 ---
        EncodingAttributes attrs = new EncodingAttributes();
        attrs.setOutputFormat("mp4"); // 输出格式
        attrs.setAudioAttributes(audio);
        attrs.setVideoAttributes(video);

        // --- 4. 执行转码 ---
        try {
            Encoder encoder = new Encoder();
            MultimediaObject multimediaObject = new MultimediaObject(source);
            encoder.encode(multimediaObject, target, attrs, new ProgressListener());
        } catch (EncoderException e) {
            // Jave2 的异常包含了详细的 FFmpeg 输出，便于调试
            log.error("FFmpeg 编码异常", e);
            throw e;
        }

        return target;
    }

    /**
     * 获取视频文件的播放时长（单位：毫秒）。
     *
     * @param videoFile 视频文件
     * @return 视频时长（毫秒）
     * @throws EncoderException 如果读取媒体信息失败
     */
    public static long getVideoDuration(File videoFile) throws EncoderException {
        MultimediaObject multimediaObject = new MultimediaObject(videoFile);
        MultimediaInfo mediaInfo = multimediaObject.getInfo();
        return mediaInfo.getDuration()/1000;
    }

    /**
     * 一个简单的进度监听器，用于在控制台打印转码进度。
     */
    private static class ProgressListener implements EncoderProgressListener {

        @Override
        public void sourceInfo(MultimediaInfo multimediaInfo) {

        }

        @Override
        public void progress(int percentage) {
            if (percentage > 0 && percentage <= 100) {
                log.info("转码进度: {}", percentage);
            }
        }

        @Override
        public void message(String message) {
            // FFmpeg 输出的其他信息
            // System.out.println("FFmpeg message: " + message);
        }
    }

    public static void main(String[] args) {
        // 示例：将项目根目录下的 "input.mov" 转换为 "output.mp4"
        File sourceVideo = new File( "E://1//新闻联播测试.mp4"); // 替换为你的源视频文件
        File targetMp4 = new File( "E://1//TRANS_新闻联播测试2222.mp4");   // 转换后的目标文件

        try {
            System.out.println("开始视频转码...");
            convertToH264Mp4(sourceVideo);
            System.out.println("视频转码成功！输出文件位于: " + targetMp4.getAbsolutePath());
        } catch (Exception e) {
            log.error("视频转码失败", e);
        }
    }

}
