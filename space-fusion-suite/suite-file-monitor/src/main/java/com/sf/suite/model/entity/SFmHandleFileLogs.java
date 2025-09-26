package com.sf.suite.model.entity;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

import com.sf.core.utils.FileUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.suite.model.dto.FileHandleEventDTO;
import com.sf.suite.model.enums.FileHandleStatusEnum;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 
 * </p>
 *
 * @author Wh
 * @since 2025-09-12
 */
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("s_fm_handle_file_logs")
public class SFmHandleFileLogs implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 电脑用户ID
     */
    private Long computerUserId;

    /**
     * 用户ID
     */
    private String ipAddr;


    /**
     * 文件路径
     */
    private String fileName;

    /**
     * 文件路径
     */
    private String filePath;

    /**
     * 文件内容
     */
    private String fileContent;

    /**
     * 更新时间
     */
    private LocalDateTime fileUpdateTime;

    /**
     * 是否为超大文件
     */
    private boolean bigFile;

    /**
     * 0. 文件内容分析中	1. 文件超大，文件回传	2. 文件初步监测异常，文件回传	3. 文件回传完成，结果待确认	4.文件内容正常	5. 文件内容异常
     */
    private FileHandleStatusEnum handleStatus;

    /**
     * 文件存储路径
     */
    private String storagePath;

    /**
     * 添加时间
     */
    private LocalDateTime createAt;

    /**
     * 文件大小
     */
    private Long fileSize;

    public String notifyJson() {
        return JacksonUtil.toJsonString(Map.of("dataId", String.valueOf(id), "path", filePath));
    }

    public SFmHandleFileLogs(FileHandleEventDTO.FileInfo fileInfo) {
        this.id = IdUtil.getSnowflakeNextId();
        this.fileName = FileUtil.getName(fileInfo.getFilePath());
        this.filePath = fileInfo.getFilePath();
        this.fileSize = fileInfo.getFileSize();
        this.bigFile = fileInfo.isBigFile();
        this.handleStatus = FileHandleStatusEnum.ANALYZING;
        this.createAt = LocalDateTime.now();
        this.fileUpdateTime = fileInfo.getFileUpdateTime();
        this.fileContent = fileInfo.getFileContent();
    }
}