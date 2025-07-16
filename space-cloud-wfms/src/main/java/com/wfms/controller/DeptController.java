package com.wfms.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.wfms.bo.CommonResponse;
import com.wfms.constant.SystemGlobalConstant;
import com.wfms.constant.UserRoleGlobalConstant;
import com.wfms.dto.dept.SaveDeptDto;
import com.wfms.entity.BDept;
import com.wfms.entity.SUser;
import com.wfms.enums.DeptType;
import com.wfms.service.IBDeptService;
import com.wfms.service.ISUserService;
import com.wfms.vo.dept.DeptVo;
import com.wfms.vo.user.UserSelectVO;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@RestController
@RequestMapping("/dept")
@Api(tags = "部门相关接口")
public class DeptController {

    @Autowired
    private IBDeptService deptService;

    @Autowired
    private ISUserService userService;

    @ApiOperation(value = "保存部门信息")
    @PostMapping("/save")
    @SaCheckPermission(orRole = {UserRoleGlobalConstant.SYS_MANAGE})
    public CommonResponse<String> save(@RequestBody @Valid SaveDeptDto deptDto) {
        if (!deptDto.isAdd()) {
            BDept checkEty = deptService.getById(deptDto.getId());
            if (ObjectUtil.isNull(checkEty)) {
                return CommonResponse.errorId();
            }
        }
        BDept dept = deptDto.transEty();
        if (ObjectUtil.isNotNull(deptDto.getParentId()) && !deptDto.getParentId().equals(SystemGlobalConstant.DEF_PARENT_ID)) {
            BDept checkEty = deptService.getById(deptDto.getParentId());
            if (ObjectUtil.isNull(checkEty)) {
                return CommonResponse.errorId();
            }
            dept.appendDeptInfo(checkEty.getDeptName());
        }
        deptService.saveOrUpdate(dept);
        return CommonResponse.success();
    }

    @ApiOperation(value = "删除部门")
    @PostMapping("/remove")
    @SaCheckPermission(orRole = {UserRoleGlobalConstant.SYS_MANAGE})
    public CommonResponse<String> remove(@ApiParam("部门ID") @RequestParam Long dataId) {
        Set<Long> removeIds = deptService.lambdaQuery().eq(BDept::getParentId, dataId).list().stream().map(BDept::getId).collect(Collectors.toSet());
        removeIds.add(dataId);
        deptService.lambdaUpdate().in(BDept::getId, removeIds).remove();
        userService.lambdaUpdate().in(SUser::getDeptId, removeIds).set(SUser::getDeptId, SystemGlobalConstant.DEF_PARENT_ID).update();
        return CommonResponse.success();
    }

    @ApiOperation(value = "部门列表")
    @PostMapping("/list")
    @SaCheckPermission(orRole = {UserRoleGlobalConstant.SYS_MANAGE})
    public CommonResponse<List<DeptVo>> list(boolean filter) {
        List<DeptVo> retList = new ArrayList<>();
        List<BDept> deptList = deptService.list();
        Map<Long, List<BDept>> deptGroup = deptList.stream().collect(Collectors.groupingBy(BDept::getParentId));
        deptList.stream().filter(item -> SystemGlobalConstant.DEF_PARENT_ID.equals(item.getParentId())).sorted(Comparator.comparing(BDept::getDeptName)).forEach(item -> {
            DeptVo level1Vo = DeptVo.transVo(item);
            retList.add(level1Vo);
            deptGroup.getOrDefault(item.getId(), new ArrayList<>()).stream().sorted(Comparator.comparing(BDept::getDeptName)).forEach(subItem -> {
                level1Vo.getChildren().add(DeptVo.transVo(subItem));
            });
        });
        DeptVo defDeptVo = new DeptVo(SystemGlobalConstant.DEF_PARENT_ID, "未分配-系统", SystemGlobalConstant.DEF_PARENT_ID, DeptType.DEPT);
        retList.add(defDeptVo);
        defDeptVo.getChildren().add(new DeptVo(SystemGlobalConstant.DEF_PARENT_ID, "未分配-系统", SystemGlobalConstant.DEF_PARENT_ID, DeptType.GROUP));
        if (filter) {
            retList.removeIf(item -> CollectionUtil.isEmpty(item.getChildren()));
        }
        return CommonResponse.success(retList);
    }

    @ApiOperation(value = "部门用户列表")
    @PostMapping("/selectList")
    @SaCheckPermission(orRole = {UserRoleGlobalConstant.SYS_MANAGE, UserRoleGlobalConstant.COMMON_USER})
    public CommonResponse<List<UserSelectVO>> selectList() {
        List<UserSelectVO> retList = new ArrayList<>();
        List<BDept> deptList = deptService.list();
        Map<Long, List<BDept>> deptGroup = deptList.stream().collect(Collectors.groupingBy(BDept::getParentId));
        Map<Long, List<SUser>> userMap = userService.lambdaQuery().select(SUser::getTechGroup, SUser::getId, SUser::getDeptId, SUser::getNickname).list().stream().collect(Collectors.groupingBy(SUser::getDeptId));
        deptList.stream().filter(item -> SystemGlobalConstant.DEF_PARENT_ID.equals(item.getParentId())).sorted(Comparator.comparing(BDept::getDeptName)).forEach(item -> {
            UserSelectVO level1Vo = DeptVo.transSelectVo(item);
            retList.add(level1Vo);
            deptGroup.getOrDefault(item.getId(), new ArrayList<>()).stream().sorted(Comparator.comparing(BDept::getDeptName)).forEach(subItem -> {
                UserSelectVO level2Vo = DeptVo.transSelectVo(subItem);
                level2Vo.setChildren(userMap.getOrDefault(subItem.getId(), new ArrayList<>()).stream().sorted(Comparator.comparing(SUser::getNickname)).map(sItem -> sItem.transSelect()).collect(Collectors.toList()));
                level1Vo.getChildren().add(level2Vo);
            });
        });
        return CommonResponse.success(retList);
    }

}
