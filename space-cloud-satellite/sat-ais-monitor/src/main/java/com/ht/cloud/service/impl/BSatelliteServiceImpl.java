package com.ht.cloud.service.impl;

import cn.hutool.core.io.FileUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BSatelliteMapper;
import com.ht.cloud.model.bo.CxwPushConfig;
import com.ht.cloud.model.bo.ais.AisExtractConfig;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.service.IBSatelliteService;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.JacksonUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author JiaChengLai
 * @since 2024-07-31
 */
@Service
public class BSatelliteServiceImpl extends ServiceImpl<BSatelliteMapper, BSatellite> implements IBSatelliteService {

    @Autowired
    private BSatelliteMapper satelliteMapper;

    @Override
    public List<BSatellite> getAisSatelliteList() {
        return lambdaQuery().isNotNull(BSatellite::getAisConfig).list();
    }

    @Override
    public AisExtractConfig getAisExtractConfig(String fileName) {
        String sateCode = FileUtil.getName(fileName).split("_")[0];
        List<BSatellite> satelliteList = getAisSatelliteList();
        for (BSatellite satellite : satelliteList) {
            AisExtractConfig aisExtractConfig = JacksonUtil.parseObject(satellite.getAisConfig(), AisExtractConfig.class);
            if (aisExtractConfig.getSatCode().equals(sateCode)) {
                aisExtractConfig.putSatInfo(satellite);
                return aisExtractConfig;
            }
        }
        throw new InvalidParamException("文件名异常 " + fileName);
    }

    @Override
    public boolean checkCxyPermission(Long satelliteId) {
        CxwPushConfig cxwPushConfig = getCxyPushConfig();
        return cxwPushConfig.getDetailConfigList().stream().filter(item -> item.getSatelliteId().equals(satelliteId) && item.isEnable()).count() > 0;
    }

    @Override
    public CxwPushConfig getCxyPushConfig() {
        return JacksonUtil.parseObject(satelliteMapper.getCxyPushConfig(), CxwPushConfig.class);
    }

    @Override
    public void updateCxyPushConfig(CxwPushConfig pushDto) {
        satelliteMapper.updateCxyPushConfig(JacksonUtil.toJsonString(pushDto));
    }

    @Override
    public Map<Long, String> getSatelliteNameMap() {
        return satelliteMapper.getSatelliteNameList().stream().collect(Collectors.toMap(BSatellite::getId, BSatellite::getCnName));
    }

}
