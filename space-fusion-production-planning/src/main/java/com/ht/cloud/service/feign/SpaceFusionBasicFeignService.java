package com.ht.cloud.service.feign;


import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.OfficeStatusEnum;
import com.sf.core.model.vo.system.SystemApiVo;
import com.sf.core.model.vo.user.UserBasicInfoVo;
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
    @GetMapping("/dept/nameIdMapped")
    CommonResponse<Map<String, Long>> nameIdMapped();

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
     * 用户映射集合
     *
     * @return
     */
    @GetMapping("/user/nameMapping")
    CommonResponse<Map<String, UserBasicInfoVo>> getUserNameMapping(@RequestParam(name = "officeStatus") OfficeStatusEnum officeStatus);

}
