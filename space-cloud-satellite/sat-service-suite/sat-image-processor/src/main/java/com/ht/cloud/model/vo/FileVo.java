package com.ht.cloud.model.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FileVo {

    private String fileName;

    private Long updateTime = 0L;

    private Long fileSize = 0L;

}
