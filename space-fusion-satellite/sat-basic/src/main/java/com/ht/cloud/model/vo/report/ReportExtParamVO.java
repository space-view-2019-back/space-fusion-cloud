package com.ht.cloud.model.vo.report;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class ReportExtParamVO {

    //提取文本的标题。
    private String title;

    //提取正文摘要
    private String contentSummary;

    // 参数索引
    private List<ReportParamVO> codeList;

}