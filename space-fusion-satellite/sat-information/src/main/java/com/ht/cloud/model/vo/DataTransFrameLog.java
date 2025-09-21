package com.ht.cloud.model.vo;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class DataTransFrameLog {

    private Long count;

    private Integer type;

    private String code;

    private String filePath;

}
