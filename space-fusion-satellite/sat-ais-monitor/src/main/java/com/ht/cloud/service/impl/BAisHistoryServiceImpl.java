package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.CharsetUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.extra.ssh.Sftp;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.constant.SatSystemGlobalConstant;
import com.ht.cloud.dao.mapper.BAisHistoryMapper;
import com.ht.cloud.model.dto.data.QueryAisHistoryDto;
import com.ht.cloud.model.entity.BAisHistory;
import com.ht.cloud.model.entity.BFtpConfig;
import com.ht.cloud.model.entity.RAisPushHistory;
import com.ht.cloud.model.enums.AisPushChannelEnum;
import com.ht.cloud.model.enums.AisPushStatusEnum;
import com.ht.cloud.model.enums.FileTypeEnum;
import com.ht.cloud.service.IBAisHistoryService;
import com.ht.cloud.service.IBFtpConfigService;
import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.service.IRAisPushHistoryService;
import com.ht.cloud.utils.ServiceUtil;
import com.sf.core.exception.InvalidParamException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author JiaChengLai
 * @since 2024-08-01
 */
@Slf4j
@Service
public class BAisHistoryServiceImpl extends ServiceImpl<BAisHistoryMapper, BAisHistory> implements IBAisHistoryService {

    @Autowired
    public IBFtpConfigService ftpConfigService;

    @Autowired
    public IRAisPushHistoryService aisPushHistoryService;

    @Autowired
    public BAisHistoryMapper aisHistoryMapper;

    @Autowired
    public IBSatelliteService satelliteService;

    @Override
    public void pushOhx(BAisHistory ohxHistory, File aisFile) {
        try {
            log.info("{} 推送至【瓯海星】", ohxHistory.getFileName());
            BFtpConfig ftpConfig = ServiceUtil.instance.getFtpConfigService().lambdaQuery().eq(BFtpConfig::getType, FileTypeEnum.AIS_PUSH.getType()).last(SatSystemGlobalConstant.LAST_ONE).one();
            if (ObjectUtil.isNotNull(ftpConfig)) {
                Sftp ftp = new Sftp(ftpConfig.getHost(), ftpConfig.getPort(), ftpConfig.getFtpUser(), ftpConfig.getFtpPwd(), CharsetUtil.CHARSET_UTF_8);
                ftp.put(aisFile.getPath(), ftpConfig.getUploadPath() + "/" + ohxHistory.getFileName(), Sftp.Mode.OVERWRITE);
                ftp.close();
                changePushStatus(ohxHistory, AisPushStatusEnum.SUCCESS);
            } else {
                throw new InvalidParamException("未配置【瓯海星】推送");
            }
        } catch (Exception e) {
            log.error("{} 推送至【瓯海星】失敗", ohxHistory.getFileName(), e);
            changePushStatus(ohxHistory, AisPushStatusEnum.FAIL);
        }
    }

    public void changePushStatus(BAisHistory ohxHistory, AisPushStatusEnum pushStatus) {
        aisPushHistoryService.save(RAisPushHistory.makeOhx(ohxHistory.getId(), pushStatus, ohxHistory.getObsPath()));
        lambdaUpdate().set(BAisHistory::getLastPushTime, LocalDateTime.now()).eq(BAisHistory::getId, ohxHistory.getId()).update();
    }

    @Override
    public Page<BAisHistory> listPage(QueryAisHistoryDto queryDto) {
        Page<BAisHistory> historyPage = aisHistoryMapper.listPage(queryDto);
        List<BAisHistory> historyList = historyPage.getRecords();
        if (CollectionUtil.isNotEmpty(historyList)) {
            Map<Long, String> sateNameMap = satelliteService.getSatelliteNameMap();
            List<Long> historyIdList = historyList.stream().map(BAisHistory::getId).collect(Collectors.toList());
            Map<Long, List<RAisPushHistory>> aisPushMap = aisPushHistoryService.lambdaQuery().in(RAisPushHistory::getHistoryId, historyIdList)
                    .eq(ObjectUtil.isNotNull(queryDto.getPushChannel()), RAisPushHistory::getPushChannel, queryDto.getPushChannel())
                    .eq(ObjectUtil.isNotNull(queryDto.getPushStatus()), RAisPushHistory::getPushStatus, queryDto.getPushStatus())
                    .ne(RAisPushHistory::getPushChannel, AisPushChannelEnum.PUSH_DFH)
                    .list().stream().collect(Collectors.groupingBy(RAisPushHistory::getHistoryId));
            List<RAisPushHistory> emptyList = new ArrayList<>();
            historyList.forEach(aisHistory -> {
                aisHistory.setSateName(sateNameMap.get(aisHistory.getSatelliteId()));
                aisHistory.setAisPushChannelMap(
                        aisPushMap.getOrDefault(aisHistory.getId(), emptyList).stream().collect(Collectors.groupingBy(RAisPushHistory::getPushChannel)));
            });
        }
        return historyPage;
    }

}
