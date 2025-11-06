package com.sf.biz.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.dto.process.RemoveProcessDTO;
import com.sf.biz.model.dto.receivable.SchemeCreateDTO;
import com.sf.biz.model.dto.receivable.SchemeQueryDTO;
import com.sf.biz.model.dto.receivable.SchemeUpdateDTO;
import com.sf.biz.model.entity.BReceivableScheme;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.biz.model.vo.receivable.SchemeQueryVO;
import com.sf.core.model.bo.user.LoginUserInfo;
import jakarta.validation.Valid;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author Wh
 * @since 2025-10-24
 */
public interface IBReceivableSchemeService extends IService<BReceivableScheme> {

    Long create(@Valid SchemeCreateDTO createDTO, LoginUserInfo loginInfo);

    Long updateScheme(@Valid SchemeUpdateDTO createDTO, LoginUserInfo loginInfo);

    void removeScheme(RemoveProcessDTO removeProcessDTO, LoginUserInfo loginInfo);

    Page<SchemeQueryVO> listPage(@Valid SchemeQueryDTO queryDTO);
}
