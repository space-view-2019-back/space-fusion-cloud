package com.ht.cloud.model.vo.report;

import com.ht.cloud.model.enums.AnalyzeTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @program: sat-manager-cloud
 * @description: 遥测参数统计条件
 * @author: JiachengLai
 * @create: 2023-07-05
 **/
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ParamAnalyzeVO {

    /**
     * 分析条件唯一ID
     */
    private Long id;

    /**
     * 主参数id
     */
    private ConditionalParamVO mainParam;

    /**
     * 关联参数id
     */
    private List<ConditionalParamVO> relatedParams;

    /**
     * 统计方式
     */
    private AnalyzeTypeEnum analyzeType;

}
