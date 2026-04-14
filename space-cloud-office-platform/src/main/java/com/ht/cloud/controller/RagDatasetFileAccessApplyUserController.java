package com.ht.cloud.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.rag.RagDatasetFileAccessApplyUserBatchDeleteDTO;
import com.ht.cloud.model.dto.rag.QueryBRagDatasetFileAccessApplyUserDTO;
import com.ht.cloud.model.dto.rag.SaveBRagDatasetFileAccessApplyUserDTO;
import com.ht.cloud.model.entity.BRagDatasetFileAccessApplyUser;
import com.ht.cloud.model.vo.rag.BRagDatasetFileAccessApplyUserVo;
import com.ht.cloud.service.IBRagDatasetFileAccessApplyUserService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

/**
 * 知识库文件可访问性审批部门负责人管理控制器
 *
 * @author Wh
 * @since 2026-04-09
 */
@Slf4j
@RestController
@RequestMapping("/ragDatasetFileAccessApplyUser")
@SatPermission(apiDesc = "知识库文件可访问性审批部门负责人管理接口")
public class RagDatasetFileAccessApplyUserController {

    @Autowired
    private IBRagDatasetFileAccessApplyUserService ragDatasetFileAccessApplyUserService;

    /**
     * 分页查询列表
     */
    @PostMapping("/getListPage")
    @SatPermission(apiDesc = "分页查询列表")
    public CommonResponse<Page<BRagDatasetFileAccessApplyUserVo>> getListPage(@RequestBody QueryBRagDatasetFileAccessApplyUserDTO query) {
        return CommonResponse.success(ragDatasetFileAccessApplyUserService.getListPage(query));
    }

    /**
     * 新增/修改（id 为空时新增，不为空时修改）
     */
    @PostMapping("/saveOrUpdate")
    @SatPermission(apiDesc = "新增/修改")
    public CommonResponse<BRagDatasetFileAccessApplyUser> saveOrUpdate(@Valid @RequestBody SaveBRagDatasetFileAccessApplyUserDTO dto) {
        return CommonResponse.success(ragDatasetFileAccessApplyUserService.saveOrUpdateRagDatasetFileAccessApplyUser(dto));
    }

    /**
     * 删除单条
     */
    @PostMapping("/remove")
    @SatPermission(apiDesc = "删除")
    public CommonResponse<?> remove(@RequestParam Long id) {
        ragDatasetFileAccessApplyUserService.removeRagDatasetFileAccessApplyUser(id);
        return CommonResponse.success();
    }

    /**
     * 批量删除
     */
    @PostMapping("/batchRemove")
    @SatPermission(apiDesc = "批量删除")
    public CommonResponse<?> batchRemove(@Valid @RequestBody RagDatasetFileAccessApplyUserBatchDeleteDTO dto) {
        ragDatasetFileAccessApplyUserService.batchRemoveRagDatasetFileAccessApplyUser(dto.getIds());
        return CommonResponse.success();
    }
}