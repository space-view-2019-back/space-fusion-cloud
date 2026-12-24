package com.sf.biz.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.biz.model.dto.project.ProjectWeeklyProgressDTO;
import com.sf.biz.model.entity.BProjectsWeeklyProgress;
import com.sf.biz.model.vo.project.ProjectWeeklyProgressVO;
import com.sf.core.model.bo.user.LoginUserInfo;

import java.util.List;

/**
 * <p>
 * 项目周进展 服务类
 * </p>
 * <p>
 * 以「项目ID + 周期截止日」为唯一标识做幂等写入：同一周期重复提交只覆盖内容，不产生重复行。
 * </p>
 *
 * @author Wh
 * @since 2026-12-18
 */
public interface IBProjectsWeeklyProgressService extends IService<BProjectsWeeklyProgress> {

    /**
     * 批量写入项目周进展（幂等：同周期覆盖）
     * <p>内容为空的周期不落库。</p>
     *
     * @param projectId    项目ID
     * @param projectNumber 项目代号快照
     * @param items        周进展列表
     * @param source       数据来源：1-导入，2-手工填报
     * @param currentUser  当前登录用户
     */
    void saveWeeklyProgress(Long projectId, String projectNumber, List<ProjectWeeklyProgressDTO> items,
                             Integer source, LoginUserInfo currentUser);

    /**
     * 查询项目的周进展列表
     * <p>按周期起始日升序返回；供后续「按项目ID取进展列表」接口使用。</p>
     *
     * @param projectId 项目ID
     * @return 周进展列表
     */
    List<ProjectWeeklyProgressVO> listByProjectId(Long projectId);

    /**
     * 批量查询多个项目的周进展列表
     * <p>仅用于列表页一次性取回多个项目的周进展记录，避免逐项目查询。</p>
     *
     * @param projectIds 项目ID集合
     * @return 周进展列表，按周期起始日升序
     */
    List<ProjectWeeklyProgressVO> listByProjectIds(List<Long> projectIds);

}
