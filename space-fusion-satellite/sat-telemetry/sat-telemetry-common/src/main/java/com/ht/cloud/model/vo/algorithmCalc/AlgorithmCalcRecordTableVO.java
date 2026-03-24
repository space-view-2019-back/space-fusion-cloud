package com.ht.cloud.model.vo.algorithmCalc;

import com.baomidou.mybatisplus.annotation.TableField;
import com.ht.cloud.model.entity.BAlgorithmCalcRecord;
import lombok.Data;

/**
 * 算法计算结果记录 Table 查询 VO，用于 queryForTable 接口追加展示
 * createTime 同时作为星上时间和入库时间
 */
@Data
public class AlgorithmCalcRecordTableVO extends BAlgorithmCalcRecord {
    /**
     * 算法处理描述（来自 s_algorithm.algorithm_result_desc）
     */
    @TableField(exist = false)
    private String algorithmResultDesc;
}
