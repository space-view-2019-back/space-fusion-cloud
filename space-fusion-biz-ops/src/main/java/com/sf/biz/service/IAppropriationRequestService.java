package com.sf.biz.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.biz.model.dto.contract.AppropriationRequestPageQueryDTO;
import com.sf.biz.model.dto.contract.AppropriationRequestSaveDTO;
import com.sf.biz.model.entity.BAppropriationRequest;
import com.sf.biz.model.vo.contract.AppropriationRequestVO;
import com.sf.core.model.bo.CommonResponse;

/**
 * <p>
 * 合同经费拨款请示 服务类
 * </p>
 *
 * @since 2026-11-13
 */
public interface IAppropriationRequestService extends IService<BAppropriationRequest> {

    /**
     * 新增/修改合同经费拨款请示
     *
     * @param saveDTO       拨款请示保存DTO
     * @param currentUserId 当前登录人
     * @return 拨款请示ID
     */
    CommonResponse<Long> saveAppropriationRequest(AppropriationRequestSaveDTO saveDTO, Long currentUserId);

    /**
     * 合同经费拨款请示详情
     *
     * @param id 拨款请示ID
     * @return 详情VO
     */
    AppropriationRequestVO getAppropriationRequestDetail(Long id);

    /**
     * 分页查询合同经费拨款请示
     *
     * @param page 查询参数
     * @return 分页结果
     */
    Page<AppropriationRequestVO> listPage(AppropriationRequestPageQueryDTO page);

    /**
     * 删除合同经费拨款请示（逻辑删除）
     *
     * @param id 拨款请示ID
     */
    void deleteAppropriationRequest(Long id);
}
