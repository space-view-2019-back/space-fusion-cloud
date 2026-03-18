package com.ht.cloud.model.vo.param;

import cn.hutool.core.util.ObjectUtil;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ht.cloud.model.entity.BParamData;
import com.ht.cloud.model.entity.SAlgorithm;
import com.ht.cloud.model.vo.algorithmCalc.BAlgorithmCalcRecordVO;
import com.ht.cloud.utils.NumberFormatUtil;
import com.sf.core.utils.DateUtil;
import lombok.Data;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ConcurrentSkipListSet;

@Data
public class ParamChartInfoVO {

    /**
     * 最大值
     */
    private Double maxValue;

    /**
     * 最大预览值
     */
    private Double maxViewValue;
    /**
     * 最小值
     */
    private Double minValue;

    /**
     * 最小预览值
     */
    private Double minViewValue;

    /**
     * 参数ID值
     */
    private ConcurrentSkipListSet<Object[]> paramDataList;

    @JsonIgnore
    private ConcurrentLinkedQueue<Double> valueList = new ConcurrentLinkedQueue<>();

    public ParamChartInfoVO() {
        paramDataList = new ConcurrentSkipListSet<>(
                Comparator.comparing(a -> (Timestamp) a[0]));
        maxValue = 0.0;
        minValue = 0.0;
    }

    public void add(BParamData paramData) {
        String curValue = NumberFormatUtil.formatToFourDecimalWithUnit(paramData.getParamValue()) ;

       Double transDouble   =   Double.valueOf(curValue);

        if(ObjectUtil.isNull(transDouble)){
            System.out.println("transDouble1 ===>>> "+transDouble);
            System.out.println("transDouble 2===>>> "+transDouble);
        }
        valueList.add(transDouble);
        paramDataList.add( new Object[]{paramData.getSatelliteTime(), curValue, paramData.getParamValueDetail()});
    }

    public void add(BAlgorithmCalcRecordVO record) {
        double val = record.getCalcResult() != null ? record.getCalcResult().doubleValue() : 0.0;
        String curValue = NumberFormatUtil.formatToFourDecimalWithUnit(val);
        Double transDouble = Double.valueOf(curValue);
        valueList.add(transDouble);
        Map<String, String> mappingMap = SAlgorithm.parseParamMappingOptions(record.getAlgorithmResultDesc());
        String paramValueDetail = Objects.nonNull(mappingMap) ? mappingMap.get(String.valueOf(record.getCalcResult())) : String.valueOf(record.getCalcResult());
        paramDataList.add(new Object[]{DateUtil.toTimestamp(record.getCreateTime()), curValue, paramValueDetail});
    }

    public void end() {
        // 将线程安全的队列内容复制到一个本地的、非线程安全的 List 中进行处理
        List<Double> valueListSnapshot = new ArrayList<>(valueList);
        Collections.sort(valueListSnapshot);
        minValue = valueListSnapshot.getFirst();
        maxValue = valueListSnapshot.getLast();

        // 2. 计算数据范围
        double range = maxValue - minValue; //

        // 3. 定义留白比例 (padding ratio)，20% 是一个很好的选择
        double paddingRatio = 0.2; // 20%

        // 4. 计算留白的大小
        double padding = range * paddingRatio; // 63.0 * 0.1 = 6.3

        // 5. 计算最终的Y轴上下限
        minViewValue = Double.valueOf(NumberFormatUtil.formatToFourDecimalWithUnit(  minValue - padding));
        maxViewValue =Double.valueOf(NumberFormatUtil.formatToFourDecimalWithUnit( maxValue + padding));

    }
}
