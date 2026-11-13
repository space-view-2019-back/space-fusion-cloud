package com.sf.biz.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.biz.model.dto.contract.ReceiptNoticePageQueryDTO;
import com.sf.biz.model.dto.contract.ReceiptNoticeSaveDTO;
import com.sf.biz.model.entity.BReceiptNotice;
import com.sf.biz.model.vo.contract.ReceiptNoticeVO;
import com.sf.core.model.bo.CommonResponse;

/**
 * <p>
 * 到款通知单 服务类
 * </p>
 *
 * @since 2026-11-13
 */
public interface IBReceiptNoticeService extends IService<BReceiptNotice> {

    /**
     * 新增/修改到款通知单
     *
     * @param saveDTO       到款通知单保存DTO
     * @param currentUserId 当前登录人
     * @return 到款通知单ID
     */
    CommonResponse<Long> saveReceiptNotice(ReceiptNoticeSaveDTO saveDTO, Long currentUserId);

    /**
     * 到款通知单详情
     *
     * @param id 到款通知单ID
     * @return 详情VO
     */
    ReceiptNoticeVO getReceiptNoticeDetail(Long id);

    /**
     * 分页查询到款通知单
     *
     * @param page 查询参数
     * @return 分页结果
     */
    Page<ReceiptNoticeVO> listPage(ReceiptNoticePageQueryDTO page);

    /**
     * 删除到款通知单（逻辑删除）
     *
     * @param id 到款通知单ID
     */
    void deleteReceiptNotice(Long id);
}
