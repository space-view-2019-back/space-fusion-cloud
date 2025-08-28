package com.ht.cloud.model.vo;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class DataTransSummary {

    private Long totalCount;

    private Long rightCount;

    private Long errorCount;
}
