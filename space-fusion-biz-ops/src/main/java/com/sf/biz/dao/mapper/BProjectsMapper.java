package com.sf.biz.dao.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.bo.ProjectAmountBO;
import com.sf.biz.model.dto.project.ProjectPageQueryDTO;
import com.sf.biz.model.entity.BProjects;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sf.biz.model.vo.ProjectPageVO;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

/**
 * <p>
 * 项目信息主表 Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-09-22
 */
public interface BProjectsMapper extends BaseMapper<BProjects> {

    Page<ProjectPageVO> listPage(ProjectPageQueryDTO queryDTO);

    /**
     * 批量聚合项目维度的「已收款」与「到期未收款」
     * <p>
     * 口径：
     * <ul>
     *     <li>已收款：节点收款单中「已确认」（confirm_status = 'CONFIRMED'）的单据金额合计；</li>
     *     <li>到期未收款：计划时间已到（planned_date &lt;= today）的收款合同节点，
     *         取「节点金额 − 该节点已确认收款额」的净额（下限 0）。</li>
     * </ul>
     * 仅统计传入的项目ID范围，避免全表聚合。
     * </p>
     *
     * @param projectIds 项目ID集合（分页当页数据）
     * @param today      基准日（判定节点是否到期）
     * @return 项目ID → 金额聚合结果（无数据的项目不会出现在结果中）
     */
    List<ProjectAmountBO> sumProjectAmount(@Param("projectIds") List<Long> projectIds,
                                            @Param("today") LocalDate today);
}
