package com.ht.cloud.model.dto.meeting;

import com.ht.cloud.model.entity.BAiMeetingAudio;
import com.sf.core.utils.FileUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import java.io.*;
import java.time.LocalDateTime;


@Slf4j
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AIMeetingAudioDTO {

    /**
     * 文件
     */
    private  File file;

    /**
     * 默认WAV头
     */
    private AudioFormat format =  new AudioFormat(
                 16000,     // sampleRate: 16000Hz
                         16,        // sampleSizeInBits: 16位
                         1,         // channels: 单声道
                         true,      // signed: 有符号
                         false      // bigEndian: 小端
    );


    /**
     * 写入流
     */
    private  FileOutputStream out;

    /**
     * 会议室id 非序列化json
     */
    private BAiMeetingAudio aiMeetingAudio;

    private int dataSize = 0;

    private void writeWavHeaderPlaceholder() throws IOException {
        byte[] header = new byte[44]; // 空头部
        out.write(header);
    }
    public void write(byte[] audioBytes) throws IOException {
        out.write(audioBytes);
        dataSize += audioBytes.length;
        aiMeetingAudio.setEndAt(LocalDateTime.now());
        log.info("{} 写入数据", file.getName());
    }

    public void close() throws IOException {
        out.flush();
        out.close();
        fixWavHeader();
    }

    private void fixWavHeader() throws IOException {
        try (RandomAccessFile raf = new RandomAccessFile(file, "rw")) {
            int byteRate = (int) (format.getSampleRate() * format.getChannels() * format.getSampleSizeInBits() / 8);
            int blockAlign = format.getChannels() * format.getSampleSizeInBits() / 8;

            raf.seek(0);
            raf.writeBytes("RIFF");
            raf.writeInt(Integer.reverseBytes(36 + dataSize));
            raf.writeBytes("WAVE");

            raf.writeBytes("fmt ");
            raf.writeInt(Integer.reverseBytes(16)); // PCM
            raf.writeShort(Short.reverseBytes((short) 1)); // PCM
            raf.writeShort(Short.reverseBytes((short) format.getChannels()));
            raf.writeInt(Integer.reverseBytes((int) format.getSampleRate()));
            raf.writeInt(Integer.reverseBytes(byteRate));
            raf.writeShort(Short.reverseBytes((short) blockAlign));
            raf.writeShort(Short.reverseBytes((short) format.getSampleSizeInBits()));

            raf.writeBytes("data");
            raf.writeInt(Integer.reverseBytes(dataSize));
        }
    }


    public static AIMeetingAudioDTO  make(String filePath, Long createBy) {
       return  new AIMeetingAudioDTO(new File(filePath),new BAiMeetingAudio(FileUtil.getName(filePath),filePath,createBy));
    }

    public AIMeetingAudioDTO(File file,BAiMeetingAudio aiMeetingAudio) {
        this.file = file;
        try {
            this.out = new FileOutputStream(file);
            writeWavHeaderPlaceholder();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        this.aiMeetingAudio = aiMeetingAudio;

    }
}
