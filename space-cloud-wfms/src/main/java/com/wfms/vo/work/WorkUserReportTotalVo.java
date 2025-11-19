package com.wfms.vo.work;

import cn.hutool.core.util.ObjectUtil;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.wfms.constant.SystemGlobalConstant;
import com.wfms.entity.BDingClockRecord;
import com.wfms.entity.SWorkTimeRecord;
import com.wfms.util.CommonUtil;
import com.wfms.util.TimeNumberConverUtil;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;


@Slf4j
@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class WorkUserReportTotalVo {

    @ApiModelProperty(value = "用户名")
    private String username;

    @ApiModelProperty(value = "用户报表")
    private List<WorkUserReportVo> reportVos;

    public WorkUserReportTotalVo(String username) {
        this.username = username;
        this.reportVos = new ArrayList<>();
    }

    public void calcTotal() {

        WorkUserReportVo totalVo = new WorkUserReportVo(SystemGlobalConstant.EMPTY_DATA, "总计");

        AtomicInteger workTimeTempTotal = new AtomicInteger(), factWorkTimeTempTotal = new AtomicInteger();

        List<AtomicReference<BigDecimal>> detailDataCountList = new ArrayList<>();
        for (int idx = 0; idx < reportVos.get(0).getDetailDataList().size(); idx++) {
            detailDataCountList.add(new AtomicReference<BigDecimal>());
        }
        reportVos.stream().filter(item -> !"序号".equals(item.getSeqNo())).forEach(workUserReportVo -> {
            workTimeTempTotal.addAndGet(workUserReportVo.getWorkTimeTempTotal());
            factWorkTimeTempTotal.addAndGet(workUserReportVo.getFactWorkTimeTempTotal());
            for (int idx = 0; idx < workUserReportVo.getDetailDataList().size(); idx++) {
                String data = workUserReportVo.getDetailDataList().get(idx);
                if (!SystemGlobalConstant.EMPTY_DATA.equals(data)) {
//                    detailDataCountList.get(idx).addAndGet(Integer.parseInt(data));
                    AtomicReference<BigDecimal> bigDecimalAtomicReference = detailDataCountList.get(idx);
                    if(Objects.isNull(bigDecimalAtomicReference.get()))
                    {
                        bigDecimalAtomicReference.set(new BigDecimal(BigInteger.ZERO));
                    }
                    BigDecimal detailDataCount = bigDecimalAtomicReference.get();
                    bigDecimalAtomicReference.set(detailDataCount.add(new BigDecimal(data)));
                }
            }
        });
        // 转化分钟为小时
        BigDecimal workTimeTempTotalTransHours= TimeNumberConverUtil.minutesConvertToHours(workTimeTempTotal.get());
        BigDecimal factWorkTimeTempTotalTransHours= TimeNumberConverUtil.minutesConvertToHours(factWorkTimeTempTotal.get());

        totalVo.setDetailDataList(detailDataCountList.stream().map(item -> (Objects.nonNull(item.get()) && item.get().compareTo(BigDecimal.ZERO) > 0) ? String.valueOf(item.get()) : SystemGlobalConstant.EMPTY_DATA).collect(Collectors.toList()));
        totalVo.setWorkTimeTotal(workTimeTempTotalTransHours.compareTo(BigDecimal.ZERO) > 0 ? String.valueOf(workTimeTempTotalTransHours) : SystemGlobalConstant.EMPTY_DATA);
        totalVo.setFactWorkTimeTotal(factWorkTimeTempTotalTransHours.compareTo(BigDecimal.ZERO) > 0 ? String.valueOf(factWorkTimeTempTotalTransHours) : SystemGlobalConstant.EMPTY_DATA);

        reportVos.add(totalVo);
    }
}
