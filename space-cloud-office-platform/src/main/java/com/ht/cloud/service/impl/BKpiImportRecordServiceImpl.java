package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ReUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.kpi.KpiGradeScaleDTO;
import com.ht.cloud.model.dto.kpi.QueryKpiImportRecordDTO;
import com.ht.cloud.model.dto.kpi.SaveKpiImportRecordDTO;
import com.ht.cloud.model.entity.BKpiImportRecord;
import com.ht.cloud.dao.mapper.BKpiImportRecordMapper;
import com.ht.cloud.model.vo.kpi.KpiImportRecordPageVo;
import com.ht.cloud.service.IBKpiImportRecordService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.service.IBUserKpiService;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * <p>
 * 人事导入kpi数据 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2026-01-22
 */
@Service
public class BKpiImportRecordServiceImpl extends ServiceImpl<BKpiImportRecordMapper, BKpiImportRecord> implements IBKpiImportRecordService {

    @Autowired
    private IBUserKpiService userKpiService;

    @Override
    public CommonResponse<?> addRecord(SaveKpiImportRecordDTO dto, Long loginUserId) {

        List<KpiGradeScaleDTO> kpiGradeScaleDTOList = userKpiService.getKpiGradeScale();
        // 校验等级
        if (!userKpiService.validateLevel(dto.getLevel(), kpiGradeScaleDTOList)) {
            throw new InvalidParamException("等级不存在，请选择正确的等级");
        }
        
        // 构建实体对象
        BKpiImportRecord entity = new BKpiImportRecord();
        entity.setPlanName(dto.getPlanName());
        entity.setPeriod(dto.getPeriod());
        entity.setExamUserId(dto.getExamUserId());
        entity.setLevel(dto.getLevel());
        entity.setImportUserId(loginUserId);
        entity.setCreateBy(loginUserId);
        entity.setCreateAt(LocalDateTime.now());

        // 从 period 解析年份并设置日期
        parsePeriodAndSetDates(entity, dto.getPeriod());

        // 保存
        boolean success = this.save(entity);
        if (!success) {
            throw new InvalidParamException("新增失败");
        }

        return CommonResponse.success("新增成功");
    }

    @Override
    public CommonResponse<?> editRecord(SaveKpiImportRecordDTO dto, Long loginUserId) {
        if (Objects.isNull(dto.getId())) {
            return CommonResponse.validateError("id不能为空");
        }
        List<KpiGradeScaleDTO> kpiGradeScaleDTOList = userKpiService.getKpiGradeScale();
        // 校验等级
        if (!userKpiService.validateLevel(dto.getLevel(), kpiGradeScaleDTOList)) {
            throw new InvalidParamException("等级不存在，请选择正确的等级");
        }

        // 查询原记录
        BKpiImportRecord entity = this.getById(dto.getId());
        if (Objects.isNull(entity)) {
            return CommonResponse.error("记录不存在");
        }

        // 更新字段
        entity.setPlanName(dto.getPlanName());
        entity.setPeriod(dto.getPeriod());
        entity.setExamUserId(dto.getExamUserId());
        entity.setLevel(dto.getLevel());
        entity.setUpdateBy(loginUserId);
        entity.setUpdateAt(LocalDateTime.now());

        // 从 period 解析年份并设置日期
        parsePeriodAndSetDates(entity, dto.getPeriod());

        // 保存
        boolean success = this.updateById(entity);
        if (!success) {
            throw new InvalidParamException("编辑失败");
        }

        return CommonResponse.success("编辑成功");
    }


    @Override
    public CommonResponse<?> deleteRecord(List<Long> ids) {
        if (CollectionUtil.isEmpty(ids)) {
            return CommonResponse.validateError("请选择要删除的记录");
        }

        // 批量删除
        boolean success = this.removeByIds(ids);
        if (!success) {
            throw new InvalidParamException("删除失败");
        }

        return CommonResponse.success("删除成功");
    }

    @Override
    public Page<KpiImportRecordPageVo> listPage(QueryKpiImportRecordDTO queryDto) {
        // 调用Mapper的分页查询方法
        return baseMapper.listPage(queryDto);
    }

    /**
     * 从考核期中解析年份并设置日期
     * 
     * @param entity 实体对象
     * @param period 考核期，如"2025全年度"、"2025年度"
     */
    private void parsePeriodAndSetDates(BKpiImportRecord entity, String period) {
        if (period == null || period.trim().isEmpty()) {
            return;
        }

        // 使用正则表达式提取年份（4位数字）
        String yearStr = ReUtil.getGroup1("(\\d{4})", period);
        if (yearStr != null) {
            try {
                int year = Integer.parseInt(yearStr);
                // 设置考核起止日期（该年的第一天和最后一天）
                LocalDate examStartDate = LocalDate.of(year, 1, 1);
                LocalDate examEndDate = LocalDate.of(year, 12, 31);
                
                entity.setExamStartDate(examStartDate);
                entity.setExamEndDate(examEndDate);
                // 评估日期与考核日期相同
                entity.setCommentStartDate(examStartDate);
                entity.setCommentEndDate(examEndDate);
            } catch (Exception e) {
                // 解析失败，不设置日期
            }
        }
    }
}
