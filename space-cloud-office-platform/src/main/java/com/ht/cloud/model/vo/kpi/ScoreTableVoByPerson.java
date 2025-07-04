package com.ht.cloud.model.vo.kpi;

import lombok.Data;
import java.util.List;
import java.util.Map;

/**
 * 行转列结构的评分表VO
 */
@Data
public class ScoreTableVoByPerson {
    /**
     * 表头
     */
    private List<Map<String, Object>> titleList;

    /**
     * 详情数据
     */
    private List<Map<String, Object>> detailList;

    /**
     * 脚注
     */
    private List<String> footList;
} 