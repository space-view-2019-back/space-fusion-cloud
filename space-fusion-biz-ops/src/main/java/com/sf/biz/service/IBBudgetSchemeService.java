package com.sf.biz.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.dto.process.RemoveProcessDTO;
import com.sf.biz.model.dto.budget.SchemeCreateDTO;
import com.sf.biz.model.dto.budget.SchemeQueryDTO;
import com.sf.biz.model.dto.budget.SchemeUpdateDTO;
import com.sf.biz.model.entity.BBudgetScheme;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.biz.model.vo.budget.SchemeQueryVO;
import com.sf.core.model.bo.user.LoginUserInfo;
import jakarta.validation.Valid;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author Wh
 * @since 2025-11-20
 */
public interface IBBudgetSchemeService extends IService<BBudgetScheme> {

    Long create(@Valid SchemeCreateDTO createDTO, LoginUserInfo loginInfo);

    Long updateScheme(@Valid SchemeUpdateDTO createDTO, LoginUserInfo loginInfo);

    void removeScheme(RemoveProcessDTO removeProcessDTO, LoginUserInfo loginInfo);

    Page<SchemeQueryVO> listPage(@Valid SchemeQueryDTO queryDTO);
}
