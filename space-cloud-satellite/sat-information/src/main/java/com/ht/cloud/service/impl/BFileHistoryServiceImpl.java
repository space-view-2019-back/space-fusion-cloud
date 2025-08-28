package com.ht.cloud.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.CharsetUtil;
import cn.hutool.extra.ssh.Sftp;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.controller.ProviderController;
import com.ht.cloud.dao.mapper.BFileHistoryMapper;
import com.ht.cloud.model.bo.hy.ReqFilePush;
import com.ht.cloud.model.entity.BFileHistory;
import com.ht.cloud.model.entity.BFtpConfig;
import com.ht.cloud.model.enums.FileTypeEnum;
import com.ht.cloud.model.enums.hy.HuanYuApiEnum;
import com.ht.cloud.service.IBFileHistoryService;
import com.ht.cloud.service.IBFtpConfigService;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.service.IRedisService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author wh
 * @since 2021-08-05
 */
@Slf4j
@Service
public class BFileHistoryServiceImpl extends ServiceImpl<BFileHistoryMapper, BFileHistory> implements IBFileHistoryService {
    @Autowired
    private IRedisService redisService;

    @Autowired
    private IBFtpConfigService ftpConfigService;

    @Autowired
    private ProviderController providerController;

    @Override
    public void handleFtpFile() {
        String redisKey = "SMC:INFORMATION:LOCK:HANDLEFILE:%s";
        FileTypeEnum[] fileEnums = {FileTypeEnum.KEY_PUSH};
        for (FileTypeEnum fileEnum : fileEnums) {
            VirtualThreadExecutorSingleton.getInstance().execute(() -> {
                String redisLockKey = String.format(redisKey, fileEnum.getType().toUpperCase());
                Object obj = redisService.get(redisLockKey);
                if (obj != null) {
                    return;
                }
                redisService.set(redisLockKey, 1, 60 * 2);
                List<BFileHistory> fileList = this.lambdaQuery()
                        .eq(BFileHistory::getType, fileEnum.getType())
                        .eq(BFileHistory::getStatus, fileEnum.getHandleStatus())
                        .eq(BFileHistory::getType, fileEnum.getType())
                        .list();
                if (CollectionUtil.isEmpty(fileList)) {
                    redisService.del(redisLockKey);
                    return;
                }
                switch (fileEnum) {
                    case KEY_PUSH:
                        handleKeyPush(fileList, 3L, fileEnum);
                        break;
                    default:
                        redisService.del(redisLockKey);
                        return;
                }
                this.saveOrUpdateBatch(fileList);
                redisService.del(redisLockKey);
            });
        }
    }

    private void handleKeyPush(List<BFileHistory> fileList, Long providerId, FileTypeEnum fileEnum) {
        BFtpConfig ftpConfig = ftpConfigService.lambdaQuery().eq(BFtpConfig::getProviderId, providerId).eq(BFtpConfig::getType, fileEnum.getType()).one();
        Sftp ftp = new Sftp(ftpConfig.getHost(), ftpConfig.getPort(), ftpConfig.getFtpUser(), ftpConfig.getFtpPwd(), CharsetUtil.CHARSET_UTF_8);
        List<ReqFilePush> push = new ArrayList<>();
        for (BFileHistory fileHis : fileList) {
            String uploadPath = ftpConfig.getUploadPath().concat("/").concat(fileHis.getFileName());
            File srcFile = FileUtil.file(fileHis.getSrcFilePath());
            if (!srcFile.exists()) {
                log.error("文件{}不存在。。。。id#{}", fileHis.getSrcFilePath(), fileHis.getId());
                fileHis.setUpdateTime(LocalDateTime.now());
                fileHis.setStatus(fileHis.getStatus() + 1);
                continue;
            }
            boolean uploadSuccess = ftp.upload(uploadPath, srcFile);
            log.info("上传文件#{},上传结果为：{}", uploadPath, uploadSuccess);
            if (uploadSuccess) {
                fileHis.setTarFilePath(uploadPath);
                fileHis.setUpdateTime(LocalDateTime.now());
                fileHis.setStatus(fileHis.getStatus() + 1);
                ReqFilePush pushInfo = new ReqFilePush();
                BeanUtil.copyProperties(fileHis, pushInfo);
                pushInfo.setFilePath(fileHis.getTarFilePath());
                pushInfo.setFunCode(HuanYuApiEnum.FILE_PUSH_NOTIFY.getFunCode());
                pushInfo.setProviderId(providerId);
                push.add(pushInfo);
            }
        }
        ftp.close();
        try {
            providerController.infoFilePushNotify(push);
        } catch (Exception e) {
            log.error("调用微服务失败", e);
        }
    }

}
