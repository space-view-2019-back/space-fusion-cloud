package com.sf.biz.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.biz.model.dto.budget.QueryBudgetTemplateDTO;
import com.sf.biz.model.dto.budget.SaveBudgetTemplateDTO;
import com.sf.biz.model.entity.BBudgetTemplate;
import com.sf.biz.model.vo.budget.BudgetTemplateVO;
import com.sf.core.model.vo.VueSelectVO;

import java.util.List;

/**
 * <p>
 * 项目预算模板 服务类
 * </p>
 *
 * @author Wh
 * @since 2026-11-16
 */
public interface IBBudgetTemplateService extends IService<BBudgetTemplate> {

    /**
     * 分页查询
     *
     * @param dto 查询条件
     * @return 分页结果
     */
    Page<BudgetTemplateVO> listPage(QueryBudgetTemplateDTO dto);

    /**
     * 保存（id为空新增，否则修改）
     *
     * @param dto    模板参数
     * @param userId 当前登录人
     * @return 模板ID
     */
    Long saveTemplate(SaveBudgetTemplateDTO dto, Long userId);

    /**
     * 删除（被科目树或预算引用时禁止删除）
     *
     * @param id 模板ID
     */
    void removeTemplate(Long id);

    /**
     * 下拉选项（供预算科目配置、预算编制选择模板）
     *
     * @return 模板下拉列表
     */
    List<VueSelectVO> options();

}
