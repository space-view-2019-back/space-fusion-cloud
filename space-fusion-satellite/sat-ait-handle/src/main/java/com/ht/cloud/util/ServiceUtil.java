package com.ht.cloud.util;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.bean.copier.CopyOptions;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.cache.AitDynamicDataSourceCache;
import com.ht.cloud.model.entity.BParaClass;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.model.vo.redis.AitCommandVO;
import com.sf.core.utils.JacksonUtil;
import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Getter
@Component
public class ServiceUtil {
    public static Long SERVICE_ID = 999L;

    /* 用于调用 @Autowired注入的参数 */
    public static ServiceUtil instance;

    @Setter
    private  AitDynamicDataSourceCache aitDynamicDataSourceCache;


    /*=======================遥测参数相关缓存==================================*/
    /**
     * KEY:PARENT_GUID
     */
    @Setter
    private Map<Long, List<BParaClass>> satellitePackageMap = new HashMap<>();
    /**
     * 遥测包和遥测参数的内存缓存
     * KEY: PARA_CLASS_GUID + PARENT_GUID
     */
    @Setter
    private Map<String, List<BParam>> packageParamMap = new HashMap<>();

    /**
     * GUID - SID
     */
    private Map<Long, Long> satCodeMap = new HashMap<>();


    /**
     * KEY:卫星ID
     */
    @Setter
    private ConcurrentHashMap<Long, AitCommandVO> satelliteCommandMap = new ConcurrentHashMap<>();

    @PostConstruct
    public void init() {
        instance = this;
    }

    public void aitDynamicDataSourceCache(AitDynamicDataSourceCache aitDynamicDataSourceCache) {
       setAitDynamicDataSourceCache(aitDynamicDataSourceCache);
    }

    public String getParamKey(Long satId,Long paramId) {
       return String.format("%s_%s", satId, paramId);
    }
    public String getParamKey(Long satId,String paramId) {
        return String.format("%s_%s", satId, paramId);
    }

    public String time(String time) {
        return time.substring(0, 19);
    }

    public AitCommandVO putCommand(AitCommandVO command) {
        Long key = command.getStarCode();
        return satelliteCommandMap.compute(key, (k, oldVal) -> {
            // 1) 缓存没有：直接放入
            if (oldVal == null) return command;
            // 2) waterId 不同：视为新指令，整体替换
            if (!Objects.equals(command.getWaterId(), oldVal.getWaterId())) return command;

            // 3) waterId 相同：合并属性——使用 command 的非空字段覆盖 oldVal
            BeanUtil.copyProperties(command, oldVal,
                    CopyOptions.create().setIgnoreNullValue(true));
            return oldVal; // 保持旧引用，已被合并更新
        });
    }

    public static void main(String[] args) {
        AitCommandVO cacheVo = new AitCommandVO()
                ,command = new AitCommandVO();

        cacheVo.setWaterId("111");
        command.setWaterId("111");

        cacheVo.setStarCode(111L);
        command.setStarCode(111L);
        cacheVo.setCackDesc("111111");
        command.setCommandName("test");

        ServiceUtil util = new ServiceUtil();

        System.out.println(JacksonUtil.toJsonString(util.putCommand(command)));
        System.out.println(JacksonUtil.toJsonString(util.putCommand(cacheVo)));
    }
}
