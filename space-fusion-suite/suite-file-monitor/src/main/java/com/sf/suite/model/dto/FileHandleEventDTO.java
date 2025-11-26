package com.sf.suite.model.dto;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.sf.core.utils.JacksonUtil;
import com.ht.cloud.model.entity.SFmEventHandleQueue;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class FileHandleEventDTO {

    /**
     * 设备编号
     */
    @NotBlank
    private String hostName;

    /**
     * 电脑用户名
     */
    @NotBlank
    private String userName;

    /**
     * 用户IP
     */
    private String ipAddr;

    /**
     * 嵌套对象，对应 JSON 中的 fileInfo 字段
     */
    private FileInfo fileInfo;


    @Data
    public static class FileInfo {

        /**
         * 文件路径
         */
        private String filePath;

        // 文件大小通常很大，使用 long 类型更合适
        /**
         * 文件大小
         */
        private Long fileSize;

        /**
         * 文件内容
         */
        private String fileContent;

        /**
         * 更新时间
         */
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
        private LocalDateTime fileUpdateTime;

        /**
         * 是否为超大文件
         */
        private boolean bigFile;
    }

    public  SFmEventHandleQueue  transEty(){
        return new SFmEventHandleQueue(JacksonUtil.toJsonString(this));
    }

}
