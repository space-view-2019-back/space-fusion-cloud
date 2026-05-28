package com.ht.cloud.model.vo.report;

import com.ht.cloud.model.enums.ReportParamTypeEnum;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class ReportParamVO {

    /**
     * 参数代号
     */
    private String paraCode;

    /**
     * 参数名称
     */
    private String paraName;

    /**
     * 包ID
     */
    private List<Long> keys;

    //参数类型：RANGE=区间类(电压、电流、温度等)，COUNT=计数类(次数、累计值等)，STATUS=状态类(通/断、开/关等)
    private ReportParamTypeEnum type;

    //正常范围，仅当 type=1 时填写
    private String rang;

}