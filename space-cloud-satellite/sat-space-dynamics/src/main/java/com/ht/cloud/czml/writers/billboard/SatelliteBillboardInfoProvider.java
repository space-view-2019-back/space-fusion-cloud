package com.ht.cloud.czml.writers.billboard;

import cesiumlanguagewriter.CesiumImageFormat;
import cesiumlanguagewriter.CesiumResource;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

/**
 * @program: sat-manager-cloud
 * @description: BillboardInfoProvider实现类，提供卫星广告牌的基本信息。
 * @author: JiachengLai
 * @create: 2024-02-11
 **/
public class SatelliteBillboardInfoProvider extends BillboardInfoProvider {

    public SatelliteBillboardInfoProvider() {
        try {
            PathMatchingResourcePatternResolver pathMatchingResourcePatternResolver = new PathMatchingResourcePatternResolver();
            Resource[] resources = pathMatchingResourcePatternResolver.getResources("classpath:images/satellite.png");
            this.imageProperty = CesiumResource.fromStream(resources[0].getInputStream(), CesiumImageFormat.PNG);
        } catch (Exception var4) {
            var4.printStackTrace();
        }

        this.showProperty = true;
        this.scaleProperty = 0.15D;
    }
}
