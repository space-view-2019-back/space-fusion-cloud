package com.ht.cloud.model.vo.file;

import com.ht.cloud.enums.CourseContentTypeEnum;
import com.sf.core.utils.AESUtil;
import com.sf.core.utils.JacksonUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class FileCacheVO {

    /**
     * 源文件名
     */
    private String srcName;


    /**
     * 存储文件名
     */
    private String storageName;

    /**
     * 存储路径
     */
    private String storagePath;

    private boolean upload;

    /**
     * 视频类型
     */
    private CourseContentTypeEnum contentType;

    public FileCacheVO(String srcName, String storageName, String storagePath,CourseContentTypeEnum contentType) {
        this.srcName = srcName;
        this.storageName = storageName;
        this.contentType = contentType;
        this.storagePath = storagePath;
        this.upload = true;
    }

    public FileCacheVO(String srcName, String storageName) {
        this.srcName = srcName;
        this.storageName = storageName;
        this.upload = false;
    }

    public String aesKey() {
        return AESUtil.encrypt(JacksonUtil.toJsonString(this));
    }

    public FileShowVO showVO() {
        return new FileShowVO(srcName,contentType, aesKey());
    }

}
