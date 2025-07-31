package com.wfms.util;

import com.wfms.entity.BDate;
import com.sf.core.service.IRedisService;
import com.wfms.vo.SelectVO;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import java.io.File;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Getter
@Component
public class CacheUtil {

    /* 用于调用 @Autowired注入的参数 */
    public static CacheUtil instance;

    public String tempPath = "";

    private Map<LocalDate, BDate> dateCacheMap;

    @Autowired
    public IRedisService redisService;

    private List<SelectVO> userGroupList = new ArrayList<>();
    private List<SelectVO> deptGroupList = new ArrayList<>();
    private Map<Long, List<Long>> userKeyMap = new HashMap<>();
    private Map<Long, List<Long>> deptKeyMap = new HashMap<>();
    private Map<Long, List<Long>> rootDeptKeyMap = new HashMap<>();
    private Map<Long, String> deptNameMap = new HashMap<>();
    private Map<Long, String> userDingIdMap = new HashMap<>();
    private Map<Long, String> userNameMap = new HashMap<>();
    private Map<Long, Map<String, Boolean>> versionPermissionMap = new HashMap<>();


    @PostConstruct
    public void init() {
        instance = this;
        initTempPath();
    }

    private void initTempPath() {
        try {
            File tempFile = File.createTempFile("test", ".dat");
            tempPath = tempFile.getParent();
            tempFile.deleteOnExit();
        } catch (Exception e) {
            log.error(e.getMessage(), e);
        }
    }

    public void setDateCacheMap(Map<LocalDate, BDate> dateCacheMap) {
        this.dateCacheMap = dateCacheMap;
    }
}
