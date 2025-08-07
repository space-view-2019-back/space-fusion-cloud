package com.sf.basic.utils;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.ht.mq.service.IRocketMQService;
import com.sf.basic.model.entity.BDept;
import com.sf.basic.model.entity.BSystem;
import com.sf.basic.model.entity.SUser;
import com.sf.basic.service.*;
import com.sf.core.model.enums.OfficeStatusEnum;
import com.sf.core.model.vo.VueSelectVO;
import com.sf.core.service.IRedisService;
import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.File;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

/**
 * @program: sat_manager
 * @description: 用于调用Service层工具类
 * @author: JiachengLai
 * @create: 2020-09-02
 **/
@Slf4j
@Getter
@Component
public class ServiceUtil {

    /* 用于调用 @Autowired注入的参数 */
    public static ServiceUtil instance;
    private final Map<Long, Map<Integer, String>> paramDescMap = new HashMap<>();

    @Autowired
    public IRedisService redisService;


    @Autowired
    public ISDingTalkLogService dingTalkLogService;

    @Autowired
    public IBDeptService deptService;

    @Autowired
    public ISUserService userService;

    @Autowired
    public IRocketMQService rocketMQService;

    @Autowired
    public IBSystemService systemService;

    @Autowired
    public IDSysDictService sysDictService;

    public String tempPath = "";
    public Long pubSystemId;

    /*=====================用户相关的缓存====================================*/
    private final List<VueSelectVO> deptGroupList = new ArrayList<>();

    //存放用户所有的部门层级信息
    private final Map<Long, List<Long>> userDeptPathMap = new HashMap<>();

    private final Map<Long, List<Long>> deptKeyMap = new HashMap<>();

    private final Map<Long, List<Long>> rootDeptKeyMap = new HashMap<>();

    private final List<VueSelectVO> userGroupList = new ArrayList<>();

    private final Map<Long, String> deptNameMap = new HashMap<>();
    private final Map<Long, String> userDingIdMap = new HashMap<>();
    private final Map<Long, String> userNameMap = new HashMap<>();


    /**
     * 定义一个缓存对象，用于存储人机token
     * 使用 Caffeine 构建缓存，设置过期时间为10分钟。
     */
    public static Cache<String, String> authTokenCache = Caffeine.newBuilder().expireAfterWrite(Duration.ofMinutes(10)).build();


    @PostConstruct
    public void init() {
        instance = this;
        initTempPath();
        initUserSelect();
        initPublicSystemId();
    }

    private void initPublicSystemId() {
       this.pubSystemId = systemService.lambdaQuery().eq(BSystem::getSysCode,"public").one().getId();
    }


    private void initTempPath() {
        try {
            File tempFile = File.createTempFile("test", ".dat");
            tempPath = tempFile.getParent() + File.separator;
            tempFile.deleteOnExit();
        } catch (Exception e) {
        }
    }


    public void initUserSelect() {
        log.info("初始化用户基础信息");
        ServiceUtil.instance.getUserGroupList().clear();
        Map<Long, List<BDept>> deptGroupMap = ServiceUtil.instance.getDeptService()
                .lambdaQuery().orderByAsc(BDept::getSort).list().stream()
                .collect(Collectors.groupingBy(BDept::getParentId));
        List<SUser> userList = ServiceUtil.instance.getUserService().lambdaQuery().select(SUser::getDeptId, SUser::getMobile, SUser::getId, SUser::getDingId, SUser::getNickname, SUser::getAvatar)
                .eq(SUser::getOfficeStatus, OfficeStatusEnum.WORK).list();
        Map<Long, List<SUser>> userGroupMap = userList.stream().collect(Collectors.groupingBy(SUser::getDeptId));
        initUserSelect(deptGroupMap, userGroupMap, MenuUtil.DEF_PARENT_ID, null, null);
        new VueSelectVO().removeEmptyNode(ServiceUtil.instance.getUserGroupList());
    }

    private void initUserSelect(Map<Long, List<BDept>> deptGroupMap, Map<Long, List<SUser>> userGroupMap, Long deptId, VueSelectVO rootVo, VueSelectVO rootDeptVo) {
        List<BDept> rootDeptList = deptGroupMap.get(deptId);
        AtomicReference<VueSelectVO> refDept = new AtomicReference<>(rootDeptVo);
        if (CollectionUtil.isNotEmpty(rootDeptList)) {
            rootDeptList.forEach(dept -> {
                VueSelectVO deptVo = VueSelectVO.makeDtl(dept.getDeptName(), dept.getId());
                if(deptId.equals(MenuUtil.DEF_PARENT_ID)){
                    refDept.set(deptVo);
                }
                List<SUser> userList = userGroupMap.get(dept.getId());
                List<Long> deptKeys = ServiceUtil.instance.getDeptKeyMap().getOrDefault(dept.getParentId(), new ArrayList<>());
                List<Long> addDeptKeys = CollectionUtil.newArrayList(deptKeys);
                ServiceUtil.instance.getDeptNameMap().put(dept.getId(), dept.getDeptName());
                addDeptKeys.add(dept.getId());
                ServiceUtil.instance.getDeptKeyMap().put(dept.getId(), addDeptKeys);

                VueSelectVO deptInfoVo = VueSelectVO.makeDtl();
                BeanUtil.copyProperties(deptVo, deptInfoVo);
                if (CollectionUtil.isNotEmpty(userList)) {
                    userList.forEach(user -> {
                        deptVo.getChildren().add(VueSelectVO.makeVo(user.getNickname(), user.getId(), user.getAvatar(),refDept.get().getValue()));
                        ServiceUtil.instance.getUserDeptPathMap().put(user.getId(), addDeptKeys);
                    });
                }
                Long initDeptId = null;
                if (ObjectUtil.isNull(rootVo)) {
                    ServiceUtil.instance.getUserGroupList().add(deptVo);
                    ServiceUtil.instance.getDeptGroupList().add(deptInfoVo);
                    initDeptId = dept.getId();
                } else {
                    rootVo.getChildren().add(deptVo);
                    initDeptId = dept.getParentId();
                }
                List<Long> rootDeptKeys = ServiceUtil.instance.getRootDeptKeyMap().getOrDefault(initDeptId, new ArrayList<>());
                List<Long> rootAddDeptKeys = CollectionUtil.newArrayList(rootDeptKeys);
                rootAddDeptKeys.add(dept.getId());
                ServiceUtil.instance.getRootDeptKeyMap().put(initDeptId, rootAddDeptKeys);
                initUserSelect(deptGroupMap, userGroupMap, dept.getId(), deptVo, refDept.get());
            });
        }
    }

}
