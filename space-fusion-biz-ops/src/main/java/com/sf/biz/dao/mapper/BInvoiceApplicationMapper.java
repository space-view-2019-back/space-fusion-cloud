package com.sf.biz.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.dto.invoice.InvoiceApplicationPageQueryDTO;
import com.sf.biz.model.entity.BInvoiceApplication;
import com.sf.biz.model.vo.invoice.InvoiceApplicationVO;
import org.apache.ibatis.annotations.Param;

/**
 * <p>
 * 发票开具申请单 Mapper 接口
 * </p>
 *
 * @since 2026-11-16
 */
public interface BInvoiceApplicationMapper extends BaseMapper<BInvoiceApplication> {

    /**
     * 分页查询发票开具申请单
     */
    Page<InvoiceApplicationVO> listPage(InvoiceApplicationPageQueryDTO page);

    /**
     * 查询发票开具申请单详情
     */
    InvoiceApplicationVO getDetail(@Param("id") Long id);
}
