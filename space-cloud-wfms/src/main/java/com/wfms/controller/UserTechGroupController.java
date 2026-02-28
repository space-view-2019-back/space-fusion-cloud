package com.wfms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.wfms.dto.userTechGroup.BatchDeleteDTO;
import com.wfms.dto.userTechGroup.BatchUpdateTechGroupDTO;
import com.wfms.dto.userTechGroup.QueryUserTechGroupDTO;
import com.wfms.dto.userTechGroup.RemoveUserTechGroupDTO;
import com.wfms.dto.userTechGroup.SaveUserTechGroupDTO;
import com.wfms.service.IBUserTechGroupService;
import com.wfms.vo.userTechGroup.UserTechGroupVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import jakarta.validation.Valid;

@Slf4j
@RestController
@RequestMapping("/userTechGroup")
@Api(tags = "用户专业组配置相关接口")
@SatPermission(apiDesc = "用户专业组配置相关接口")
public class UserTechGroupController {

    @Autowired
    private IBUserTechGroupService userTechGroupService;

    /**
     * 分页查询用户专业组列表
     */
    @PostMapping("/getListPage")
    @ApiOperation(value = "获取用户专业组列表")
    @SatPermission(apiDesc = "获取用户专业组列表")
    public CommonResponse<Page<UserTechGroupVo>> getListPage(@RequestBody QueryUserTechGroupDTO query) {
        return CommonResponse.success(userTechGroupService.getListPage(query));
    }

    /**
     * 新增/修改用户专业组（id为空时新增，不为空时修改）
     */
    @PostMapping("/saveOrUpdate")
    @ApiOperation(value = "新增/修改用户专业组")
    @SatPermission(apiDesc = "新增/修改用户专业组")
    public CommonResponse<UserTechGroupVo> saveOrUpdate(@Valid @RequestBody SaveUserTechGroupDTO dto) {
        return CommonResponse.success(userTechGroupService.saveOrUpdateUserTechGroup(dto));
    }

    /**
     * 批量修改专业组（将指定ID列表的记录统一修改为目标专业组）
     */
    @PostMapping("/batchUpdateTechGroup")
    @ApiOperation(value = "批量修改专业组")
    @SatPermission(apiDesc = "批量修改专业组")
    public CommonResponse<?> batchUpdateTechGroup(@Valid @RequestBody BatchUpdateTechGroupDTO dto) {
        userTechGroupService.batchUpdateTechGroup(dto);
        return CommonResponse.success();
    }

    /**
     * 删除用户专业组（逻辑删除）
     */
    @PostMapping("/remove")
    @ApiOperation(value = "删除用户专业组")
    @SatPermission(apiDesc = "删除用户专业组")
    public CommonResponse<?> remove(@Valid @RequestBody RemoveUserTechGroupDTO dto) {
        userTechGroupService.removeUserTechGroup(dto.getId());
        return CommonResponse.success();
    }

    /**
     * 批量删除用户专业组（逻辑删除）
     */
    @PostMapping("/batchRemove")
    @ApiOperation(value = "批量删除用户专业组")
    @SatPermission(apiDesc = "批量删除用户专业组")
    public CommonResponse<?> batchRemove(@Valid @RequestBody BatchDeleteDTO dto) {
        userTechGroupService.batchRemoveUserTechGroup(dto);
        return CommonResponse.success();
    }

    /**
     * Excel 导入用户专业组
     * Excel 格式：第一列「姓名」，第二列「专业组」
     * 规则：姓名不存在整体报错；同用户专业组相同则忽略，不同则更新
     */
    @PostMapping("/importExcel")
    @ApiOperation(value = "Excel 导入用户专业组")
    @SatPermission(apiDesc = "Excel 导入用户专业组")
    public CommonResponse<?> importExcel(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return CommonResponse.error("上传文件不能为空");
        }
        String result = userTechGroupService.importUserTechGroup(file);
        return CommonResponse.success(result);
    }

    /**
     * 根据用户id查询专业组
     */
    @PostMapping("/getUserTechGroup")
    @ApiOperation(value = "根据用户id查询专业组")
    @SatPermission(apiDesc = "根据用户id查询专业组")
    public CommonResponse<String> getUserTechGroup(@RequestParam("userId") Long userId) {
        return userTechGroupService.getUserTechGroup(userId);
    }
}
