package com.wfms.service.feign;


import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.ApiTypeEnum;
import com.sf.core.model.vo.system.SystemApiVo;
import com.sf.core.model.vo.user.SysUserDeptVO;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.model.vo.user.UserInfoVO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;


@FeignClient("space-fusion-basic")
public interface SpaceFusionBasicFeignService {
    /**
     * 用户映射集合
     *
     * @return
     */
    @GetMapping("/user/getBasicInfo")
    CommonResponse<Map<Long, UserBasicInfoVo>> userBasicMap();

    /**
     * 系统字典配置
     *
     * @return
     */
    @PostMapping("/dict/getValue")
    CommonResponse<String> dictGet(@RequestParam("enumKey") String enumKey);

    /**
     * 部门名称映射集合
     * @return
     */
    @GetMapping("/dept/nameMapped")
    CommonResponse<Map<Long, String>> nameMapped();

    /**
     * 部门名称映射集合
     * @return
     */
    @GetMapping("/dept/nameMapped")
    CommonResponse<Map<String, Long>> deptNameMapped();

    /**
     * 获取当前平台应用配置
     * @return
     */
    @GetMapping("/system/platformAppConfig")
    CommonResponse<SystemApiVo> platformAppConfig(@RequestParam(name = "sysCode") String sysCode);

    /**
     * 根据部门ID列表获取这些部门及其子部门的所有员工
     * @param deptIds
     * @return
     */
    @PostMapping("/dept/getDeptIdEmployeesInfo")
    CommonResponse<Map<Long, List<UserBasicInfoVo>>> getDeptIdEmployeesInfo(@RequestBody List<Long> deptIds);

    /**
     * 用户映射集合（包含离职）非回显勿用
     *
     * @return
     */
    @GetMapping("/user/getBasicInfoAll")
    CommonResponse<Map<Long, UserBasicInfoVo>> getBasicInfoAll();

    /**
     * 获取指定用户扩展Info信息
     * @param userIds
     * @return
     */
    @PostMapping("/userExt/getUserInfoMap")
    CommonResponse<Map<Long, UserInfoVO>> getUserInfoMap(@RequestBody List<Long> userIds);


    /**
     * 获取用户对应的科室
     */
    @PostMapping("/dept/getUserListDept")
    CommonResponse<List<SysUserDeptVO>> getUserListDept(@RequestBody List<Long> userIdList);

}
