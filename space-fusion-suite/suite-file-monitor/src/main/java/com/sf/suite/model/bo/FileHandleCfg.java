package com.sf.suite.model.bo;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.sf.core.utils.JacksonUtil;
import com.sf.suite.model.entity.SFmEventHandleQueue;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
public class FileHandleCfg {

    /**
     * 大文件长度
     */
    private Long bigFileLength;

    /**
     * 最后扫描时间
     */
    private LocalDateTime lastScanTime;

    public FileHandleCfg(Long bigFileLength, LocalDateTime lastScanTime) {
        this.bigFileLength = bigFileLength;
        this.lastScanTime = lastScanTime;
    }
}
