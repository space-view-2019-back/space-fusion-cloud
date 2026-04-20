package com.ht.cloud.cache;

import cn.hutool.core.util.ClassUtil;
import com.googlecode.aviator.AviatorEvaluator;
import com.ht.cloud.config.function.base.BaseFunction;
import com.ht.cloud.service.IBPackageDataService;
import com.ht.cloud.service.IBWatchRuleService;
import com.sf.core.utils.SpringUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;


@Slf4j
@Order(3)
@Component
public class AviatorEvaluatorManager implements CommandLineRunner {



    @Override
    public void run(String... args) {
        initAviatorFunction();
        initWatchRule();
//        List<String> list = Arrays.asList(
//                "2001841183828410375",
//                "2001841183828410374",
//                "2001841183828410373",
//                "2001841183828410372",
//                "2001841183828410371",
//                "2001841183828410370",
//                "2001841183828410369",
//                "2001841183828410368"
//        );
//
//        list.forEach(item->{
//            SpringUtil.getBean(IBPackageDataService.class).createChildTable(Long.valueOf(item));
//        });
    }

    private void initWatchRule() {
        SpringUtil.getBean(IBWatchRuleService.class).initParamWatchRule();
    }

    private static void initAviatorFunction() {
        log.info("批量加载AVI解析器");
        String packagePath = "com.ht.cloud.config.function";
        ClassUtil.scanPackage(packagePath).stream().filter(item -> !item.getName().contains("base")).forEach(pck -> {
            Class<BaseFunction> functionClass = ClassUtil.loadClass(pck.getName(), true);
            try {
                AviatorEvaluator.addFunction(functionClass.newInstance());
                log.info("加载解析器 {} 成功：", functionClass.getName());
            } catch (Exception e) {
                log.error("加载失败：" + functionClass.getName(), e);
            }
        });
    }

}
