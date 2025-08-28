package com.ht.cloud.model.bo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DataFileBO {

    /**
     * 文件名
     */
    private String fileName;

    /**
     * 文件大小
     */
    private Long fileLength;


    /**
     * 检查次数
     */
    private Integer checkCount;

    public void addCount() {
        checkCount++;
    }

    public void clearCount(Long fileLength) {
        checkCount = 1;
        this.fileLength = fileLength;
    }

}
