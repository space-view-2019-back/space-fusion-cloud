package com.sf.biz.service.impl;

import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.biz.dao.mapper.BBudgetConfigMapper;
import com.sf.biz.dao.mapper.BBudgetSchemeItemMapper;
import com.sf.biz.dao.mapper.BBudgetSchemeMapper;
import com.sf.biz.dao.mapper.BBudgetTemplateMapper;
import com.sf.biz.model.dto.budget.QueryBudgetTemplateDTO;
import com.sf.biz.model.dto.budget.SaveBudgetTemplateDTO;
import com.sf.biz.model.entity.BBudgetConfig;
import com.sf.biz.model.entity.BBudgetScheme;
import com.sf.biz.model.entity.BBudgetSchemeItem;
import com.sf.biz.model.entity.BBudgetTemplate;
import com.sf.biz.model.enums.ProjectTypeEnum;
import com.sf.biz.model.vo.budget.BudgetTemplateVO;
import com.sf.biz.service.IBBudgetTemplateService;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.enums.DeleteFlagEnum;
import com.sf.core.model.vo.VueSelectVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * <p>
 * 项目预算模板 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2026-11-16
 */
@Slf4j
@Service
public class BBudgetTemplateServiceImpl extends ServiceImpl<BBudgetTemplateMapper, BBudgetTemplate> implements IBBudgetTemplateService {

    @Autowired
    private BBudgetConfigMapper budgetConfigMapper;

    @Autowired
    private BBudgetSchemeMapper budgetSchemeMapper;

    @Autowired
    private BBudgetSchemeItemMapper budgetSchemeItemMapper;

    @Override
    public Page<BudgetTemplateVO> listPage(QueryBudgetTemplateDTO dto) {
        Page<BBudgetTemplate> page = this.lambdaQuery()
                .like(StrUtil.isNotBlank(dto.getName()), BBudgetTemplate::getName, dto.getName())
                .eq(dto.getProjectType() != null, BBudgetTemplate::getProjectType, dto.getProjectType())
                .orderByAsc(BBudgetTemplate::getSort)
                .orderByAsc(BBudgetTemplate::getId)
                .page(dto);
        Page<BudgetTemplateVO> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(page.getRecords().stream().map(BudgetTemplateVO::transVO).collect(Collectors.toList()));
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long saveTemplate(SaveBudgetTemplateDTO dto, Long userId) {
        String name = StrUtil.trim(dto.getName());
        // 模板名称唯一
        long sameNameCount = this.lambdaQuery()
                .eq(BBudgetTemplate::getName, name)
                .ne(ObjectUtil.isNotNull(dto.getId()), BBudgetTemplate::getId, dto.getId())
                .count();
        if (sameNameCount > 0) {
            throw new InvalidParamException("模板名称已存在");
        }
        BBudgetTemplate template;
        if (dto.isAdd()) {
            template = new BBudgetTemplate();
            template.setName(name);
            template.setRemark(dto.getRemark());
            template.setSort(ObjectUtil.isNull(dto.getSort()) ? 0 : dto.getSort());
            template.setProjectType(ObjectUtil.isNull(dto.getProjectType())
                    ? null : ProjectTypeEnum.fromValue(dto.getProjectType()));
            template.pushCreatedInfo(userId);
            this.save(template);
        } else {
            template = this.getById(dto.getId());
            if (ObjectUtil.isNull(template)) {
                throw new InvalidParamException("预算模板不存在");
            }
            template.setName(name);
            template.setRemark(dto.getRemark());
            template.setSort(ObjectUtil.isNull(dto.getSort()) ? 0 : dto.getSort());
            template.setProjectType(ObjectUtil.isNull(dto.getProjectType())
                    ? null : ProjectTypeEnum.fromValue(dto.getProjectType()));
            template.pushUpdatedInfo(userId);
            this.updateById(template);
        }
        return template.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeTemplate(Long id) {
        BBudgetTemplate template = this.getById(id);
        if (ObjectUtil.isNull(template)) {
            throw new InvalidParamException("预算模板不存在");
        }
        // 已被科目树引用
        Long configCount = budgetConfigMapper.selectCount(Wrappers.<BBudgetConfig>lambdaQuery()
                .eq(BBudgetConfig::getBudgetTemplateId, id));
        if (configCount != null && configCount > 0) {
            throw new InvalidParamException("该模板下已配置预算科目，不可删除");
        }
        // 已被预算单据引用
        Long schemeCount = budgetSchemeMapper.selectCount(Wrappers.<BBudgetScheme>lambdaQuery()
                .eq(BBudgetScheme::getBudgetTemplateId, id)
                .eq(BBudgetScheme::getDelFlag, DeleteFlagEnum.NORMAL));
        if (schemeCount != null && schemeCount > 0) {
            throw new InvalidParamException("该模板已被预算引用，不可删除");
        }
        // 已被预算明细引用
        Long itemCount = budgetSchemeItemMapper.selectCount(Wrappers.<BBudgetSchemeItem>lambdaQuery()
                .eq(BBudgetSchemeItem::getBudgetTemplateId, id));
        if (itemCount != null && itemCount > 0) {
            throw new InvalidParamException("该模板下已有预算明细，不可删除");
        }
        this.removeById(id);
    }

    @Override
    public List<VueSelectVO> options() {
        return this.lambdaQuery()
                .orderByAsc(BBudgetTemplate::getSort)
                .orderByAsc(BBudgetTemplate::getId)
                .list()
                .stream()
                .map(item -> new VueSelectVO(item.getName(), item.getId()))
                .collect(Collectors.toList());
    }

}
