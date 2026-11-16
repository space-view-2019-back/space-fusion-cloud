package com.sf.biz.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.biz.model.dto.invoice.InvoiceApplicationPageQueryDTO;
import com.sf.biz.model.dto.invoice.InvoiceApplicationSaveDTO;
import com.sf.biz.model.entity.BInvoiceApplication;
import com.sf.biz.model.vo.invoice.InvoiceApplicationVO;
import com.sf.core.model.bo.CommonResponse;

/**
 * <p>
 * 发票开具申请单 服务类
 * </p>
 *
 * @since 2026-11-16
 */
public interface IInvoiceApplicationService extends IService<BInvoiceApplication> {

    /**
     * 新增/修改发票开具申请单
     *
     * @param saveDTO       申请单保存DTO
     * @param currentUserId 当前登录人
     * @return 申请单ID
     */
    CommonResponse<Long> saveInvoiceApplication(InvoiceApplicationSaveDTO saveDTO, Long currentUserId);

    /**
     * 发票开具申请单详情
     *
     * @param id 申请单ID
     * @return 详情VO
     */
    InvoiceApplicationVO getInvoiceApplicationDetail(Long id);

    /**
     * 分页查询发票开具申请单
     *
     * @param page 查询参数
     * @return 分页结果
     */
    Page<InvoiceApplicationVO> listPage(InvoiceApplicationPageQueryDTO page);

    /**
     * 删除发票开具申请单（逻辑删除）
     *
     * @param id 申请单ID
     */
    void deleteInvoiceApplication(Long id);
}
