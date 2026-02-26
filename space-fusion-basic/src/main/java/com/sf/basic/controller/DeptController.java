package com.sf.basic.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.sf.basic.service.IRUserDeptService;
import com.sf.basic.utils.MenuUtil;
import com.sf.basic.utils.ServiceUtil;
import com.sf.core.constant.SfCoreSystemGlobalConstant;
import com.sf.core.model.bo.CommonResponse;
import com.sf.basic.model.dto.dept.SaveDeptDto;
import com.sf.basic.model.entity.BDept;
import com.sf.basic.model.entity.SUser;
import com.sf.basic.model.vo.dept.DeptVo;
import com.sf.basic.service.IBDeptService;
import com.sf.basic.service.ISUserService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.enums.ApiTypeEnum;
import com.sf.core.model.vo.user.SysUserDeptVO;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 部门接口
 */
@Slf4j
@RestController
@RequestMapping("/dept")
@SatPermission(apiDesc = "部门接口")
public class DeptController {

    @Autowired
    private IBDeptService deptService;

    @Autowired
    private ISUserService userService;

    @Autowired
    private IRUserDeptService userDeptService;

    /**
     * 保存或更新部门信息。
     * <p>
     * 根据传入的部门信息进行保存或更新操作。如果是新增部门，且父级部门ID不为默认父级ID，则会验证父级部门的有效性。保存时还会根据父级部门的排序字段确定新部门的排序值。
     *
     * @param deptDto 包含部门信息的 `SaveDeptDto` 对象，包含新增或更新的部门信息。
     * @return CommonResponse<String> 成功时返回操作成功的消息，若部门ID或父级部门ID无效则返回错误提示。
     */
    @SatPermission(apiDesc = "保存部门信息")
    @PostMapping("/save")
    public CommonResponse<String> save(@RequestBody @Valid SaveDeptDto deptDto) {
        if (!deptDto.isAdd()) {
            BDept checkEty = deptService.getById(deptDto.getId());
            if (ObjectUtil.isNull(checkEty)) {
                return CommonResponse.errorID();
            }
        }
        BDept dept = deptDto.transEty();
        if (deptDto.isAdd() && !deptDto.getParentId().equals(MenuUtil.DEF_PARENT_ID)) {
            BDept checkEty = deptService.getById(deptDto.getParentId());
            if (ObjectUtil.isNull(checkEty)) {
                return CommonResponse.errorID();
            }
        }
        if (deptDto.isAdd()) {
            BDept lastDept = deptService.lambdaQuery().eq(BDept::getParentId, deptDto.getParentId())
                    .orderByDesc(BDept::getSort)
                    .last(SfCoreSystemGlobalConstant.LAST_ONE).one();
            int sort = 1;
            if (ObjectUtil.isNotNull(lastDept)) {
                sort += lastDept.getSort();
            }
            dept.setId(IdUtil.getSnowflakeNextId());
            dept.setSort(sort);
        }
        deptService.saveOrUpdate(dept);
        return CommonResponse.success();
    }

    /**
     * 删除指定部门。
     * <p>
     * 根据部门ID删除指定部门，并在删除前检查该部门是否包含子部门。如果存在子部门则返回错误提示。如果删除成功，还会将属于该部门的用户的部门ID重置为默认父级ID。
     *
     * @param dataId 要删除的部门ID。
     * @return CommonResponse<String> 成功时返回成功消息，若部门包含子部门则返回错误信息。
     */
    @SatPermission(apiDesc = "删除部门")
    @PostMapping("/remove")
    public CommonResponse<String> remove(@RequestParam Long dataId) {
        Set<Long> removeIds = deptService.lambdaQuery().eq(BDept::getParentId, dataId).list().stream().map(BDept::getId).collect(Collectors.toSet());
        if (CollectionUtil.isNotEmpty(removeIds)) {
            return CommonResponse.error("含有子部门，无法删除");
        }
        removeIds.add(dataId);
        deptService.lambdaUpdate().in(BDept::getId, removeIds).remove();
        userService.lambdaUpdate().in(SUser::getDeptId, removeIds).set(SUser::getDeptId, MenuUtil.DEF_PARENT_ID).update();
        return CommonResponse.success();
    }

    /**
     * 获取部门列表。
     * <p>
     * 返回所有部门的层级结构列表。该方法会根据父级部门ID将部门按层级进行分组，并构建部门的树状结构。
     *
     * @return CommonResponse<List < DeptVo>> 成功时返回包含部门层级结构的通用响应对象。
     */
    @SatPermission(apiDesc = "获取部门列表")
    @PostMapping("/list")
    public CommonResponse<List<DeptVo>> list() {
        List<BDept> deptList = deptService.list();
        Map<Long, List<BDept>> deptGroup = deptList.stream().collect(Collectors.groupingBy(BDept::getParentId));
        return CommonResponse.success(appendChildren(deptGroup, MenuUtil.DEF_PARENT_ID));
    }


    /**
     * 获取部门根列表。
     * <p>
     * 返回所有部门的层级结构列表。该方法会根据父级部门ID将部门按层级进行分组，并构建部门的树状结构。
     *
     * @return CommonResponse<List < DeptVo>> 成功时返回包含部门层级结构的通用响应对象。
     */
    @SatPermission(apiDesc = "获取部门根列表")
    @PostMapping("/rootList")
    public CommonResponse<List<DeptVo>> rootList() {
        return CommonResponse.success(deptService.lambdaQuery().eq(BDept::getParentId, MenuUtil.DEF_PARENT_ID)
                .orderByAsc(BDept::getSort).list().stream().map(DeptVo::transVo).toList());
    }

    private List<DeptVo> appendChildren(Map<Long, List<BDept>> deptGroup, Long parentId) {
        List<DeptVo> retList = new ArrayList<>();
        List<BDept> deptList = deptGroup.get(parentId);
        if (CollectionUtil.isNotEmpty(deptList)) {
            deptList.stream().sorted(Comparator.comparing(BDept::getSort)).forEach(item -> {
                DeptVo level1Vo = DeptVo.transVo(item);
                retList.add(level1Vo);
                level1Vo.setChildren(appendChildren(deptGroup, item.getId()));
            });
//            retList.removeIf(item -> CollectionUtil.isEmpty(item.getChildren()));

        }
        return retList;
    }


    /**
     * 获取部门名称映射
     * @return
     */
    @SatPermission(apiDesc = "获取部门名称映射")
    @GetMapping("/nameMapped")
    public CommonResponse<?> nameMapped() {
        return CommonResponse.success(ServiceUtil.instance.getDeptNameMap());
    }

    /**
     * 获取部门名称映射
     * @return
     */
    @SatPermission(apiDesc = "获取部门名称与ID的映射",type = ApiTypeEnum.SYSTEM_API)
    @GetMapping("/nameIdMapped")
    public CommonResponse<?> nameIdMapped() {
        Map<String,Long> transMap = new HashMap<>();
        ServiceUtil.instance.getDeptNameMap().forEach((key,val)->{
            transMap.put(val,key);
        });
        return CommonResponse.success(transMap);
    }

    /**
     * 根据部门ID列表获取这些部门及其子部门的所有员工
     *
     * @param deptIds 部门ID列表
     * @return 部门ID到员工列表的映射
     */
    @SatPermission(apiDesc = "根据部门ID列表获取员工", type = ApiTypeEnum.SYSTEM_API)
    @PostMapping("/getDeptIdEmployeesInfo")
    public CommonResponse<Map<Long, List<UserBasicInfoVo>>> getDeptIdEmployeesInfo(@RequestBody List<Long> deptIds) {
        return CommonResponse.success(deptService.getDeptIdEmployeesInfo(deptIds));
    }

    /**
     * 获取用户对应的所有部门
     */
    @SatPermission(apiDesc = "获取用户对应的所有部门")
    @PostMapping("/getUserDeptList")
    public CommonResponse<List<Long>> getUserDeptList(Long userId) {
        List<Long> deptIds = ServiceUtil.instance.getUserDeptPathMap().get(userId);
        return CommonResponse.success(deptIds);
    }

    /**
     * 获取用户ids对应的自己所有部门Map
     */
    @SatPermission(apiDesc = "获取用户ids对应的自己所有部门Map")
    @PostMapping("/getUserDeptListMap")
    public CommonResponse<Map<Long, List<Long>>> getUserDeptListMap(@RequestBody List<Long> userIds) {
        if(CollectionUtil.isEmpty(userIds)){
            return CommonResponse.success(new HashMap<>());
        }
        Map<Long, List<Long>> retMap = new HashMap<>();
        userIds.forEach(userId -> {
            List<Long> deptIds = ServiceUtil.instance.getUserDeptPathMap().get(userId);
            retMap.put(userId, deptIds);
        });
        return CommonResponse.success(retMap);
    }

    /**
     * 获取用户对应的科室
     */
    @SatPermission(apiDesc = "获取用户对应的科室", type = ApiTypeEnum.SYSTEM_API)
    @PostMapping("/getUserListDept")
    public CommonResponse<List<SysUserDeptVO>> getUserListDept(@RequestBody List<Long> userIdList) {
        return CommonResponse.success(userDeptService.getUserListDept(userIdList));
    }

}
