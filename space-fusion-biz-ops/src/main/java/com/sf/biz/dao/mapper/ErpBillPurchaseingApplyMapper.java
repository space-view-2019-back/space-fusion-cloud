package com.sf.biz.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sf.biz.model.entity.ErpBillPurchaseingApply;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * ERP 采购申请单 Mapper
 * </p>
 *
 * @author Wh
 * @since 2026-11-24
 */
public interface ErpBillPurchaseingApplyMapper extends BaseMapper<ErpBillPurchaseingApply> {

    /**
     * 批量写入（按主键 id 覆盖更新）
     *
     * @param list 单据列表
     * @return 写入行数
     */
    int batchUpsert(@Param("list") List<ErpBillPurchaseingApply> list);

}
