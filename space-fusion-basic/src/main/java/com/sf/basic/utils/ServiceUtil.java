package com.sf.basic.utils;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.sf.mq.service.IRocketMQService;
import com.sf.basic.constant.SystemGlobalConstant;
import com.sf.basic.model.entity.BDept;
import com.sf.basic.model.entity.BSystem;
import com.sf.basic.model.entity.RUserDept;
import com.sf.basic.model.entity.SUser;
import com.sf.basic.service.*;
import com.sf.core.model.enums.BooleanFlagEnum;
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
import java.util.*;
import java.util.function.Function;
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


    @Autowired
    public IRUserDeptService userDeptService;

    public String tempPath = "";

    public Long pubSystemId;

    /*=====================用户相关的缓存====================================*/
    //存放用户所有的部门信息 userId -> deptIds
    private final Map<Long, List<Long>> userDeptPathMap = new HashMap<>();

    // 存放部门ID的路径， 最顶层的部门ID下所有的子部门ID
    private final Map<Long, List<Long>> deptParenIdMap = new HashMap<>();

    // 存放部门ID， 最上层的部门ID
    private final Map<Long, Long> deptRootIdMap = new HashMap<>();

    //用户下拉列表
    private final List<VueSelectVO> userGroupList = new ArrayList<>();

    // 每个部门对应的名字
    private final Map<Long, String> deptNameMap = new HashMap<>();

    // 存放部门id对应的上级部门id列表 deptId -> parentDeptIds
    private final Map<Long, List<Long>> deptParentPathMap = new HashMap<>();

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
        this.pubSystemId = systemService.lambdaQuery().eq(BSystem::getPubFlag, BooleanFlagEnum.TRUE).one().getId();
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

        ServiceUtil.instance.getDeptParenIdMap().clear();
        ServiceUtil.instance.getDeptRootIdMap().clear();
        ServiceUtil.instance.getDeptNameMap().clear();

        List<BDept> deptList = ServiceUtil.instance.getDeptService().lambdaQuery().orderByAsc(BDept::getSort).list();
        deptList.forEach(dept -> {
            ServiceUtil.instance.getDeptNameMap().put(dept.getId(), dept.getDeptName());
        });
        Map<Long, List<BDept>> deptGroupMap = deptList.stream().collect(Collectors.groupingBy(BDept::getParentId));


        List<RUserDept> userDeptList = ServiceUtil.instance.getUserDeptService().lambdaQuery().list();
        userDeptPathMap.clear();
        userDeptList.stream()
                .collect(Collectors.groupingBy(RUserDept::getUserId)).forEach((userId, userDebts) -> {
                    userDeptPathMap.put(userId, userDebts.stream().map(RUserDept::getDeptId).collect(Collectors.toList()));
                });

        Map<Long, List<RUserDept>> deptUserMap = userDeptList.stream().collect(Collectors.groupingBy(RUserDept::getDeptId));

        List<SUser> userList = ServiceUtil.instance.getUserService().lambdaQuery().select(SUser::getDeptId, SUser::getMobile, SUser::getId, SUser::getDingId, SUser::getNickname, SUser::getAvatar)
                .eq(SUser::getSource, SystemGlobalConstant.SYSTEM_COM_SOURCE)
                .eq(SUser::getOfficeStatus, OfficeStatusEnum.WORK)
                .list();

        Map<Long, SUser> userMap = userList.stream().collect(Collectors.toMap(SUser::getId, Function.identity()));

        VueSelectVO parentDeptVo = VueSelectVO.makeDtl(StrUtil.EMPTY_JSON, MenuUtil.DEF_PARENT_ID);

        initDeptList( deptGroupMap, MenuUtil.DEF_PARENT_ID,null);
        initUserSelect(deptGroupMap, deptUserMap, userMap, MenuUtil.DEF_PARENT_ID, parentDeptVo);

        initDeptParentPath(deptList);

        ServiceUtil.instance.getUserGroupList().clear();
        ServiceUtil.instance.getUserGroupList().addAll(parentDeptVo.getChildren());
    }

    public void initDeptList(Map<Long, List<BDept>> deptGroupMap, Long deptId,BDept rootDept) {
        List<BDept> rootDeptList = deptGroupMap.get(deptId);
        if (CollectionUtil.isNotEmpty(rootDeptList)) {
            rootDeptList.forEach(dept -> {
                BDept  calcRootDept  = rootDept;
                if(MenuUtil.DEF_PARENT_ID.equals(deptId)){
                    calcRootDept = dept;
                }else {
                    List<Long> parentDeptKeys = CollectionUtil.newArrayList(ServiceUtil.instance.getDeptParenIdMap().getOrDefault(dept.getParentId(), new ArrayList<>()));
                    parentDeptKeys.add(dept.getParentId());
                    ServiceUtil.instance.getDeptParenIdMap().put(dept.getId(), parentDeptKeys);
                }
                ServiceUtil.instance.getDeptRootIdMap().put(dept.getId(),calcRootDept.getId());
                initDeptList(deptGroupMap, dept.getId(),calcRootDept);
            });
        }
    }

    /**
     * 初始化部门上级路径Map
     * @param deptList 所有部门列表
     */
    private void initDeptParentPath(List<BDept> deptList) {
        Map<Long, BDept> deptMap = deptList.stream().collect(Collectors.toMap(BDept::getId, Function.identity()));

        for (BDept dept : deptList) {
            List<Long> parentPath = new ArrayList<>();
            Long currentParentId = dept.getParentId();

            // 向上查找所有上级部门
            while (currentParentId != null && !MenuUtil.DEF_PARENT_ID.equals(currentParentId)) {
                BDept parentDept = deptMap.get(currentParentId);
                if (parentDept != null) {
                    parentPath.add(currentParentId);
                    currentParentId = parentDept.getParentId();
                } else {
                    break; // 避免无限循环
                }
            }

            ServiceUtil.instance.getDeptParentPathMap().put(dept.getId(), parentPath);
        }
    }

    private void initUserSelect(Map<Long, List<BDept>> deptGroupMap, Map<Long, List<RUserDept>> deptUserMap, Map<Long, SUser> userMap, Long deptId, VueSelectVO parentDeptVo) {
        List<BDept> rootDeptList = deptGroupMap.get(deptId);
        if (CollectionUtil.isNotEmpty(rootDeptList)) {
            rootDeptList.stream().sorted(Comparator.comparing(BDept::getSort)).forEach(dept -> {
                VueSelectVO deptVo = VueSelectVO.makeDtl(dept.getDeptName(), dept.getId());
                if (ObjectUtil.isNotNull(parentDeptVo)) {
                    parentDeptVo.appendChildren(deptVo);
                }
                deptUserMap.getOrDefault(dept.getId(), new ArrayList<>()).forEach(userDept -> {
                    SUser user = userMap.get(userDept.getUserId());
                    if (ObjectUtil.isNotNull(user)) {
                        deptVo.appendChildren(VueSelectVO.makeVo(user.getNickname(), user.getId(), user.getAvatar(), String.valueOf(user.getDeptId())));
                    }
                });
                initUserSelect(deptGroupMap, deptUserMap, userMap, dept.getId(), deptVo);
            });
        }
    }

}
