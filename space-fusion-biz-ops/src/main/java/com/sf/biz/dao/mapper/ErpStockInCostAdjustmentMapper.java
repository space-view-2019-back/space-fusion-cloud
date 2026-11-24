package com.sf.biz.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sf.biz.model.entity.ErpStockInCostAdjustment;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * ERP 入库成本调整单 Mapper
 * </p>
 *
 * @author Wh
 * @since 2026-11-23
 */
public interface ErpStockInCostAdjustmentMapper extends BaseMapper<ErpStockInCostAdjustment> {

    /**
     * 批量写入（按主键 id 覆盖更新）
     *
     * @param list 单据列表
     * @return 写入行数
     */
    int batchUpsert(@Param("list") List<ErpStockInCostAdjustment> list);

}
