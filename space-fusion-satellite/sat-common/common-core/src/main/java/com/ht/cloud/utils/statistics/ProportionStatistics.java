package com.ht.cloud.utils.statistics;

import cn.hutool.core.util.StrUtil;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.model.vo.report.ParamReportVO;
import com.ht.cloud.utils.FormatUtil;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * @program: sat-manager-cloud
 * @description: 比例统计工具
 * @author: JiachengLai
 * @create: 2023-07-02
 **/
@Slf4j
@NoArgsConstructor
public class ProportionStatistics {

    /**
     * 属性计数Map
     */
    private final Map<String, AtomicInteger> counterMap = new ConcurrentHashMap<>();

    /**
     * 属性总数
     */
    private final AtomicLong totalCounter = new AtomicLong(0);


    /**
     * 数据记录
     *
     * @param val 待记录数据
     */
    public void update(Object val) {
        String valStr = val.toString();
        AtomicInteger counter = counterMap.get(valStr);
        if (counter == null) {
            counterMap.put(valStr, new AtomicInteger(1));
        } else {
            counter.incrementAndGet();
        }
        totalCounter.incrementAndGet();
    }

    /**
     * 数据记录
     *
     * @param valList 待记录数据
     */
    public void update(List<Object> valList) {
        valList.stream().parallel().forEach(this::update);
    }

    /**
     * 比例统计
     */
    public Map<String, Double> calcProportion() {
        Map<String, Double> proportionMap = new HashMap<>();
        counterMap.forEach((val, counter) -> {
            proportionMap.put(val, getProportionValue(val));
        });
        return proportionMap;
    }

    /**
     * 比例统计
     */
    public List<ParamReportVO> getReportVOList() {
        List<ParamReportVO> reportVOList = new ArrayList<>();
        counterMap.forEach((val, counter) -> {
            reportVOList.add(new ParamReportVO(String.format("%s : %s", val, getProportionValue(val)) + " %"));
        });
        return reportVOList;
    }


    /**
     * 比例统计
     */
    public String reportInfo(BParam param) {
        StringBuilder builder = new StringBuilder();
        Map<Integer, String> procDescMap = param.procDescMap();
        counterMap.forEach((val, counter) -> {
            builder.append(String.format("%s : %s", procDescMap.get(Double.valueOf(val).intValue()) , getProportionValue(val))).append(" %").append(StrUtil.LF);
        });
        return builder.toString();
    }

    /**
     * 获取占比
     *
     * @param val 被获取数据
     */
    public Double getProportionValue(Object val) {
        AtomicInteger counter = counterMap.get(val);
        if (counter == null) {
            return 0.0;
        }
        long total = totalCounter.get();
        if (total == 0) {
            return 0.0;
        }
        return Double.valueOf(FormatUtil.format(counter.get() * 1.0 / total * 100, 2, RoundingMode.HALF_DOWN));
    }

    /**
     * 输出比例统计结果
     */
    public void printProportion() {
        log.info("=============================================");
        log.info("统计结果如下：");
        this.getReportVOList()
                .forEach((reportVO) -> {
                    log.info("-->{}", reportVO.getCountInfo());
                });
        log.info("=============================================");
    }

    public static void main(String[] args) {
        ProportionStatistics counter = new ProportionStatistics();
        counter.update(1);
        counter.update(1);
        counter.update(1);
        counter.update(4);
        counter.update(4);
        counter.printProportion();
    }
}
