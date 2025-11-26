package com.sf.biz.model.bo.receivable;


import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjectUtil;
import com.sf.biz.model.entity.RContractsSubjectNodes;
import com.sf.biz.model.vo.receivable.FinancialReportVO;
import com.sf.biz.util.CalcUtil;
import com.sf.core.utils.JacksonUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FinancialReportBO {


    /**
     * 报表名称
     */
    private String reportTitle;

    /**
     * 月份标题
     */
    private Set<String> timePeriods = new HashSet<>();

    /**
     * 项目标题
     */
    private Set<String> projectPeriods = new HashSet<>();

    /**
     * 报表数据
     */
    private ReportData data;

    public FinancialReportBO(String reportTitle) {
        this.reportTitle = reportTitle;
        this.data = new ReportData();
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ReportData {



        private List<ReportItem> plannedItem = new ArrayList<>();
        /**
         * 计划到款合计(时间)
         */
        private Map<String,ReportItem> plannedItemTimeMap = new HashMap<>();


        /**
         * 计划到款合计(项目)
         */
        private Map<String,ReportItem> plannedItemProjectMap = new HashMap<>();


        /**
         * 实际到款合计(时间)
         */
        private Map<String,ReportItem> actualItemTimeMap = new HashMap<>();

        /**
         * 实际到款合计(项目)
         */
        private Map<String,ReportItem> actualItemProjectMap = new HashMap<>();

    }


    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ReportItem {

        /**
         * 项目名称
         */
        private String projectName;

        /**
         * 总金额
         */
        private BigDecimal amount = BigDecimal.ZERO;

        /**
         *  月份金额
         */
        private Map<String,BigDecimal> monthlyData = new HashMap<>();

        public ReportItem(String projectName) {
            this.projectName = projectName;
        }

        public void addAmount(BigDecimal nodeAmount) {
            this.amount = CalcUtil.saveScale6(this.amount.add(nodeAmount));
        }

        public void addAmount(String timeFmt ,BigDecimal nodeAmount) {
            BigDecimal cacheAmount = monthlyData.getOrDefault(timeFmt,BigDecimal.ZERO);
            monthlyData.put(timeFmt,CalcUtil.saveScale6(cacheAmount.add(nodeAmount)));
            this.amount = CalcUtil.saveScale6(this.amount.add(cacheAmount));
        }
    }

    public static FinancialReportBO makeReport(String reportTitle){
        return new FinancialReportBO(reportTitle);
    }

    public void addContractNode(String projectName, RContractsSubjectNodes node){

        String timeFmt = dateFmt( node.getPlannedDate());

        timePeriods.add(timeFmt);
        ReportItem plannedItem =  data.getPlannedItemTimeMap().computeIfAbsent(timeFmt, k -> new ReportItem());
        plannedItem.addAmount(node.getTaxNodeAmount());

        ReportItem plannedProjectItem =  data.getPlannedItemProjectMap().computeIfAbsent(projectName, k -> new ReportItem(projectName));
        plannedProjectItem.addAmount(timeFmt,node.getTaxNodeAmount());

        List<RContractsSubjectNodes.PaymentInfo> paymentInfos = JacksonUtil.jsonToList(node.getPaymentInfo(), RContractsSubjectNodes.PaymentInfo.class);
        if(CollectionUtil.isNotEmpty(paymentInfos)){

            ReportItem actualProjectItem =  data.getActualItemProjectMap().computeIfAbsent(projectName, k -> new ReportItem(projectName));

            paymentInfos.forEach(paymentInfo->{
                String payTimeFmt = dateFmt( paymentInfo.getDate());
                ReportItem actualItem =  data.getActualItemTimeMap().computeIfAbsent(payTimeFmt, k -> new ReportItem());
                actualItem.addAmount(paymentInfo.getAmount());
                actualProjectItem.addAmount(payTimeFmt,paymentInfo.getAmount());
            });
        }
    }


    public FinancialReportVO transToVo(){

        FinancialReportVO financialReportVO = new FinancialReportVO(reportTitle);

        List<String> timeList = timePeriods.stream().sorted().toList();
        List<String> line1 = new ArrayList<>();
        line1.add(""); //填充
        line1.addAll(timeList);

        //月份
        financialReportVO.getDataList().add(line1);
        //计划到款合计的统计

        List<String> line2 = new ArrayList<>();
        line2.add("计划到款合计"); //填充
        timeList.forEach(time->{
            line2.add(CalcUtil.amountFmt(getData().getPlannedItemTimeMap().get(time).getAmount()));
        });
        financialReportVO.getDataList().add(line2);
        List<String> projectList = getData().getPlannedItemProjectMap().keySet().stream().sorted().toList();

        projectList.forEach(project->{
            List<String> line = new ArrayList<>();
            line.add(project); //填充
            ReportItem reportItem = getData().getPlannedItemProjectMap().get(project);
            timeList.forEach(time->{
                line.add(CalcUtil.amountFmt(reportItem.getMonthlyData().get(time))) ;
            });
            financialReportVO.getDataList().add(line);
        });

        List<String> line3 = new ArrayList<>();
        line3.add("实际到款合计"); //填充
        timeList.forEach(time->{
            ReportItem reportItem =  getData().getActualItemTimeMap().get(time);
            if(ObjectUtil.isNotNull(reportItem)){
                line3.add(CalcUtil.amountFmt(reportItem.getAmount()));
            }else{
                line3.add("--");
            }

        });
        financialReportVO.getDataList().add(line3);

        projectList.forEach(project->{
            List<String> line = new ArrayList<>();
            line.add(project); //填充
            ReportItem reportItem = getData().getActualItemProjectMap().get(project);
            if(ObjectUtil.isNotNull(reportItem)){
                timeList.forEach(time->{
                    line.add(CalcUtil.amountFmt(reportItem.getMonthlyData().get(time))) ;
                });
            }else{
                timeList.forEach(time->{
                    line.add("--") ;
                });
            }
            financialReportVO.getDataList().add(line);
        });
        return financialReportVO;

    }




    private String dateFmt(LocalDate date){
        return LocalDateTimeUtil.format(date,"yyyy-MM");
    }

}

