package com.sf.core.service.impl;

import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.sf.core.annotation.SatPermission;
import com.sf.core.constant.SfCoreRedisGlobalConstant;
import com.sf.core.model.bo.api.RequestApi;
import com.sf.core.model.bo.api.ServiceApi;
import com.sf.core.model.enums.ApiTypeEnum;
import com.sf.core.model.vo.permission.PermissionVo;
import com.sf.core.service.IRedisService;
import com.sf.core.service.ResourceService;
import com.sf.core.utils.JacksonUtil;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.method.RequestMappingInfoHandlerMapping;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
public class ResourceServiceServiceImpl implements ResourceService {

    // service命名：(模块.服务名称) sat-basic
    @Value("${spring.application.name}")
    private String serverName;

    private String MASTER_SERVER = "sf-";

    @Autowired
    private IRedisService redisService;

    @PostConstruct
    public void init() {
        try {
            scanResourceList();
        } catch (Exception e) {
            log.error("{} 扫描失败 ", serverName);
        }
    }

    /**
     * 扫描并注册API资源权限信息。
     * 要求：
     * 1. Controller 必须注明用途 {@link SatPermission#apiDesc()}
     * 2. API 接口必须配置 {@link SatPermission#apiDesc()}，否则抛出异常
     */
    @Override
    public void scanResourceList() {
        log.info("开始扫描【{}】API地址", serverName);
        // 获取 RequestMappingHandlerMapping 实例
        RequestMappingInfoHandlerMapping mapping = SpringUtil.getBean("requestMappingHandlerMapping", RequestMappingInfoHandlerMapping.class);

        // 存储权限信息
        Map<String, PermissionVo> permissionVoMap = new HashMap<>();

        // 权限与卫星关联的映射
        Map<String, Boolean> permissionMap = new HashMap<>();

        ServiceApi serviceApi = new ServiceApi(serverName);
        String serverModule = "common";
        if (!serverName.contains(MASTER_SERVER)) {
            serverModule = serverName.split("-")[0];
        }

        // 遍历所有的 RequestMappingInfo 和对应的 HandlerMethod
        mapping.getHandlerMethods().forEach((info, method) -> {
            // 过滤其他的路由地址
            if (!method.getBeanType().getPackageName().contains("controller")) {
                return;
            }
            // 检查 API 是否具备 @SatPermission 注解（避免接口暴露）
            SatPermission apiPermission = method.getMethodAnnotation(SatPermission.class);
            if (ObjectUtil.isNull(apiPermission)) {
//                throw  new RuntimeException(info.toString() + "  必须配置【SatPermission】");
                return;
            }
            String requestPath = info.getPathPatternsCondition().getPatterns().stream().findFirst().get().getPatternString(),
                    apiPath = String.format("%s%s", serverName, requestPath);
            serviceApi.getRequestApiList().add(new RequestApi(requestPath, apiPermission));
            // 处理有效的权限配置，将其加入权限映射中。
            if (ApiTypeEnum.OPEN_API.equals(apiPermission.type())) {
                log.info("加载API {}", apiPath);
                permissionMap.put(apiPath, apiPermission.satellite());
                SatPermission controllerPermission = method.getBeanType().getAnnotation(SatPermission.class);
                RequestMapping controllerMapping = method.getBeanType().getAnnotation(RequestMapping.class);
                PermissionVo controllerVo = permissionVoMap.getOrDefault(controllerPermission.apiDesc(), new PermissionVo(controllerMapping.value()[0], controllerPermission.apiDesc()));

                PermissionVo apiVo = new PermissionVo(apiPath, apiPermission.apiDesc(), apiPermission.satellite());
                controllerVo.getDetailList().add(apiVo);
                permissionVoMap.put(controllerPermission.apiDesc(), controllerVo);
            }
        });

        // 更新时间
        String updateTime = LocalDateTimeUtil.formatNormal(LocalDateTime.now());

        // 模块缓存
        redisService.hSet(SfCoreRedisGlobalConstant.HASH_SMC_SF_CORE_MODULE, serverModule, updateTime);

        // 模块与微服务的缓存
        redisService.hSet(String.format(SfCoreRedisGlobalConstant.HASH_SMC_SF_CORE_MODULE_SERVER, serverModule), serverName, updateTime);

        // 微服务与资源的缓存
        redisService.hSet(SfCoreRedisGlobalConstant.HASH_SMC_SF_CORE_PERMISSION_RESOURCE_MENU, serverName, JacksonUtil.toJsonString(permissionVoMap.values()));

        // API 信息缓存，避免配置异常
        redisService.hSetAll(SfCoreRedisGlobalConstant.HASH_SMC_SF_CORE_PERMISSION_RESOURCE_API, permissionMap);

        // 推送至网关进行更新
        redisService.convertAndSend(SfCoreRedisGlobalConstant.TOPIC_SF_CORE_PERMISSION_API_SYNC, serviceApi);
        log.info("扫描完成 {}", serverName);
    }

}
