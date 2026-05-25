package com.ht.cloud.startup;

import com.ht.cloud.service.IBPackageDataService;
import com.ht.cloud.service.ITDBFrameDataService;
import com.ht.cloud.service.ITDBPackageDataService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * @program: sat_manager
 * @description: 初始化TDengine
 * @author: JiachengLai
 * @create: 2023-10-27
 **/

@Slf4j
@Order(2)
@Component
@ConditionalOnProperty(name = "startup.TDengineSetupRunner.enabled", havingValue = "true", matchIfMissing = true)
public class TDengineSetupRunner implements CommandLineRunner {

    @Autowired
    private ITDBFrameDataService tdBFrameDataService;

    @Autowired
    private ITDBPackageDataService tdBPackageDataService;

    @Autowired
    private IBPackageDataService packageDataService;

    @Override
    public void run(String... args) {
        // 创建超级表
        // tdBFrameDataService.createSTable();
        // tdBPackageDataService.createSTable();
        // TDDO：创建索引（TDengine只会在超级表的第一个TAG列自动建立索引，其余都需要自己去建立）
        // this.tdBFrameDataService.createTypeIndex();
        // this.tdBPackageDataService.createTypeIndex();
//        2054843967530471424
//        packageDataService.createChildTable(null);
//        List.of("2054843967530471424").forEach(satelliteId -> {
//            packageDataService.createChildTable(Long.valueOf(satelliteId));
//        });

    }

}
