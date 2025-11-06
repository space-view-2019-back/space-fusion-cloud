package com.sf.biz.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.dto.process.RemoveProcessDTO;
import com.sf.biz.model.dto.revenue.SchemeCreateDTO;
import com.sf.biz.model.dto.revenue.SchemeQueryDTO;
import com.sf.biz.model.dto.revenue.SchemeUpdateDTO;
import com.sf.biz.model.entity.BRevenueScheme;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.biz.model.vo.revenue.SchemeQueryVO;
import com.sf.core.model.bo.user.LoginUserInfo;
import jakarta.validation.Valid;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author Wh
 * @since 2025-10-20
 */
public interface IBRevenueSchemeService extends IService<BRevenueScheme> {

    Long create(@Valid SchemeCreateDTO createDTO, LoginUserInfo currentUse);

    Long updateScheme(@Valid SchemeUpdateDTO createDTO, LoginUserInfo loginInfo);

    void removeScheme(RemoveProcessDTO removeProcessDTO,LoginUserInfo loginInfo);

    Page<SchemeQueryVO> listPage(@Valid SchemeQueryDTO queryDTO);
}
