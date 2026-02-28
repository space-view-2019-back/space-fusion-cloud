package com.wfms.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.core.model.bo.CommonResponse;
import com.wfms.dto.userTechGroup.BatchDeleteDTO;
import com.wfms.dto.userTechGroup.BatchUpdateTechGroupDTO;
import com.wfms.dto.userTechGroup.QueryUserTechGroupDTO;
import com.wfms.dto.userTechGroup.SaveUserTechGroupDTO;
import com.wfms.entity.BUserTechGroup;
import com.wfms.vo.userTechGroup.UserTechGroupVo;
import org.springframework.web.multipart.MultipartFile;

/**
 * <p>
 * 用户专业组配置表 服务类
 * </p>
 *
 * @author Wh
 * @since 2026-02-26
 */
public interface IBUserTechGroupService extends IService<BUserTechGroup> {

    /**
     * 分页查询用户专业组
     */
    Page<UserTechGroupVo> getListPage(QueryUserTechGroupDTO query);

    /**
     * 新增或修改用户专业组
     */
    UserTechGroupVo saveOrUpdateUserTechGroup(SaveUserTechGroupDTO dto);

    /**
     * 批量修改专业组
     */
    void batchUpdateTechGroup(BatchUpdateTechGroupDTO dto);

    /**
     * 单条逻辑删除
     */
    void removeUserTechGroup(Long id);

    /**
     * 批量逻辑删除
     */
    void batchRemoveUserTechGroup(BatchDeleteDTO dto);

    /**
     * Excel 导入用户专业组
     * 规则：姓名必须存在；一个用户只保留一条未删除专业组；
     * 专业组相同则忽略，不同则更新
     */
    String importUserTechGroup(MultipartFile file);

    CommonResponse<String> getUserTechGroup(Long userId);
}
