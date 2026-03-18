package com.ht.cloud.model.vo.algorithmCalc;

import com.baomidou.mybatisplus.annotation.TableField;
import com.ht.cloud.model.entity.BAlgorithmCalcRecord;
import lombok.Getter;
import lombok.Setter;

/**
 * 算法计算结果记录 VO，连表 s_algorithm 扩展 algorithmResultDesc 字段
 */
@Getter
@Setter
public class BAlgorithmCalcRecordVO extends BAlgorithmCalcRecord {

    /**
     * 算法处理描述（来自 s_algorithm.algorithm_result_desc）
     */
    @TableField(exist = false)
    private String algorithmResultDesc;
}
