package com.sf.basic.model.bo.file;

import lombok.Data;

@Data
public class RemoteFileCfg {

    /**
     * 存储路径
     */
    private String storagePath;

    /**
     * 访问路径 (127.0.0.1/test/)
     */
    private String hostPath;
}
