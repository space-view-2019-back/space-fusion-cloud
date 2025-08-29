package com.sf.core.model.dto.file;

import com.sf.core.model.enums.FileTransEnums;
import com.sf.core.utils.JacksonUtil;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class FileTransDTO {


    /**
     * 输入文件
     */
    private String srcFile;


    /**
     * 转换类型
     */
    private FileTransEnums transType;

    /**
     * 输出文件
     */
    private String outFile;

    /**
     * 输出文件
     */
    private Long outLength;


    public FileTransDTO(String srcFile, FileTransEnums transType) {
        this.srcFile = srcFile;
        this.transType = transType;
    }

    public String toJson() {
       return JacksonUtil.toJsonString(this);
    }

    public static FileTransDTO makePdfPng(String srcFile) {
        return  new FileTransDTO(srcFile,FileTransEnums.WORD_PDF_PNG);
    }

    public static FileTransDTO makeMp4H264(String srcFile) {
        return  new FileTransDTO(srcFile,FileTransEnums.VIDEO_MP4_H_364);
    }

}
