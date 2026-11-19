package com.sf.biz.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.biz.model.entity.BBudgetDetailDict;
import com.sf.core.model.vo.VueSelectVO;

import java.util.Collection;
import java.util.List;

/**
 * <p>
 * 常用明细字典 服务类
 * </p>
 *
 * @author Wh
 * @since 2026-11-18
 */
public interface IBBudgetDetailDictService extends IService<BBudgetDetailDict> {

    /**
     * 累加明细使用次数（导入/手工填写后调用）
     *
     * @param budgetTemplateId 模板ID
     * @param configId         一级科目ID
     * @param detailNames      明细名集合
     * @param userId           当前用户
     */
    void accumulate(Long budgetTemplateId, Long configId, Collection<String> detailNames, Long userId);

    /**
     * 明细下拉：按使用次数倒序
     *
     * @param budgetTemplateId 模板ID
     * @param configId         一级科目ID，可空
     * @param keyword          关键字，可空
     * @param limit            条数，默认 20
     * @return 下拉选项
     */
    List<VueSelectVO> options(Long budgetTemplateId, Long configId, String keyword, Integer limit);

}
