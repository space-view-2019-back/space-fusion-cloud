package com.sf.biz.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.dto.contract.ReceiptNoticePageQueryDTO;
import com.sf.biz.model.entity.BReceiptNotice;
import com.sf.biz.model.vo.contract.ReceiptNoticeVO;
import org.apache.ibatis.annotations.Param;

/**
 * <p>
 * 到款通知单 Mapper 接口
 * </p>
 *
 * @since 2026-11-13
 */
public interface BReceiptNoticeMapper extends BaseMapper<BReceiptNotice> {

    /**
     * 分页查询到款通知单
     */
    Page<ReceiptNoticeVO> listPage(ReceiptNoticePageQueryDTO page);

    /**
     * 查询到款通知单详情
     */
    ReceiptNoticeVO getDetail(@Param("id") Long id);
}
