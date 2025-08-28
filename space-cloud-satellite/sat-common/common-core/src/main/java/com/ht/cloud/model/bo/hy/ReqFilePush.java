package com.ht.cloud.model.bo.hy;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReqFilePush {
    /**
     * 卫星两行根数代号
     */
    private Integer satelliteCatlogNum;

    /**
     * 文件名称
     */
    private String fileName;

    /**
     * 文件大小
     */
    private Long fileSize;

    /**
     * 文件传输完整路径
     */
    private String filePath;

    /**
     * 文件的MD5值
     */
    private String md5;

    /**
     * 业务类型
     */
    private String funCode;

    /**
     * 供应商ID
     */
    private Long providerId;
}
