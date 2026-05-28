package com.ht.cloud.utils;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.model.dto.report.ParamReportDtlDTO;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.model.entity.BParamData;
import com.ht.cloud.model.enums.ReportParamTypeEnum;
import com.ht.cloud.model.vo.report.ParamReportVO;
import com.ht.cloud.utils.statistics.CountChangeStatistics;
import com.ht.cloud.utils.statistics.ProportionStatistics;
import com.ht.cloud.utils.statistics.ValueStatistics;
import com.sf.core.exception.InvalidParamException;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;


@Data
@Slf4j
@NoArgsConstructor
public class ReportParamStatistics {

    private ParamReportDtlDTO paramInfoVO;

    /**
     * 统计方式
     */
    private ReportParamTypeEnum paramType;

    /**
     * 值统计器
     */
    ValueStatistics valueStatistics = null;

    /**
     * 累计变化统计器
     */
    CountChangeStatistics countChangeStatistics = null;

    /**
     * 属性百分比统计器
     */
    ProportionStatistics proportionStatistics = new ProportionStatistics();


    public ReportParamStatistics(ParamReportDtlDTO paramInfoVO) {
        this.paramInfoVO = paramInfoVO;
        this.paramType = paramInfoVO.getType();

        switch (paramType) {
            case RANGE -> {
                this.valueStatistics = new ValueStatistics();
            }
            case COUNT -> {
                BParam mainParam = CacheManager.getBParam(paramInfoVO.getParamId());
                int modulus = (2 << (mainParam.getBitEnd() - mainParam.getBitStart() - 1));
                this.countChangeStatistics = new CountChangeStatistics(modulus);
            }
            case STATUS -> {
                this.proportionStatistics = new ProportionStatistics();
            }
            default -> throw new InvalidParamException("暂不支持的统计方式！");
        }
    }


    /**
     * 消费符合条件的数据
     */
    public void consume(Map<String, Object> data) throws Exception {
        BParamData paramData = this.getConditionalData(data);
        if (paramData == null) {
            return;
        }
        switch (paramType) {
            case RANGE: {
                this.valueStatistics.update(paramData.getParamValue());
                break;
            }
            case COUNT: {
                this.countChangeStatistics.update(paramData.getParamValue().longValue());
                break;
            }
            case STATUS: {
                this.proportionStatistics.update(paramData.getParamValueDetail());
                break;
            }
        }
    }

    /**
     * 分析结束并输出结果
     */
    public void finish(Map<String, String> reportResultMap, String reportTime) {
        //生成唯一Key:参数代号+标题时间+类型
        String reportKey = String.format("%s_%s_%s", paramInfoVO.getParamId(), reportTime, paramType.getType());
        List<ParamReportVO> result = new ArrayList<>();
        switch (paramType) {
            case RANGE: {
//                reportResultMap.put(String.format("%s_%s", reportKey, "avg"), ObjectUtil.isNull(valueStatistics.getAverage()) ? "--" : String.format("%.4f", valueStatistics.getAverage()));
                reportResultMap.put(String.format("%s_%s", reportKey, "max"), ObjectUtil.isNull(valueStatistics.getMaximum()) ? "--" : String.format("%.4f",valueStatistics.getMaximum()));
                reportResultMap.put(String.format("%s_%s", reportKey, "min"), ObjectUtil.isNull(valueStatistics.getMinimum()) ? "--" : String.format("%.4f",valueStatistics.getMinimum()));
                break;
            }
            case COUNT: {
                reportResultMap.put(String.format("%s_%s", reportKey, "nom"), String.valueOf(countChangeStatistics.getTotal()));
                break;
            }
            case STATUS: {
                reportResultMap.put(String.format("%s_%s", reportKey, "nom"), proportionStatistics.reportInfo());
                break;
            }
        }
    }

    /**
     * 对传入代消费数据进行校验
     */
    private BParamData getConditionalData(Map<String, Object> data) {
        return (BParamData) data.get(paramInfoVO.getParamId().toString());
    }
}
