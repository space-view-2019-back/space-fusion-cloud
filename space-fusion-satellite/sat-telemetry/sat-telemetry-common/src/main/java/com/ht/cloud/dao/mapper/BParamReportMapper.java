package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.entity.BParamReport;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author wang
 * @since 2023-03-22
 */
public interface BParamReportMapper extends BaseMapper<BParamReport> {


    String getQueueCondition(@Param("reportQueueId") Long reportQueueId);

    void updateQueueStatus(@Param("reportQueueId") Long reportQueueId,@Param("status") Integer status);

    void updateQueueProgress(@Param("reportQueueId")Long reportQueueId,@Param("reportProgress") BigDecimal reportProgress);
}
