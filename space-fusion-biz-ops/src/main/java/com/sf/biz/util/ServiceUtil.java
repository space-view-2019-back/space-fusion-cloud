package com.sf.biz.util;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.bean.copier.CopyOptions;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.sf.biz.model.bo.DiffJsonData;
import com.sf.biz.model.entity.BProjects;
import com.sf.biz.model.enums.DataProcessTypeEnum;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;

import java.util.*;

public class ServiceUtil {

    public static final String MIN_AMOUNT = "0.000001";
    public static final String MIN_TAX = "0";

    public static final Integer TEMPLATE_GROUP_TYPE = 5;
    public static final Long SYSTEM_ID = -1L;
    public static final String EMPTY_ARRAY_JSON = "[]";

    public static Integer getTemplateType(DataProcessTypeEnum processTypeEnum) {
        return Integer.valueOf(String.format("%s0%s", TEMPLATE_GROUP_TYPE, processTypeEnum.getType()));
    }

    public static Set<String> IGNORE_KEYS  = Set.of("createdAt","createdBy","updatedAt","updatedBy","versionId","delFlag","id","diffJsonData","nodeList","requestId");

    /**
     * 获取不同的字段属性
     * @param srcData 为null,新增
     * @param newData 为null,删除
     * @return
     */
    public static DiffJsonData getDiffObjData(Object srcData, Object newData) {
        if (ObjectUtil.isNull(srcData)) {
            return DiffJsonData.makeCreate();
        }
        if (ObjectUtil.isNull(newData)) {
            return DiffJsonData.makeDelete();
        }

        String srcJson = JacksonUtil.toJsonString(srcData), tarJson = JacksonUtil.toJsonString(newData);
        if (tarJson.equals(srcJson)) {
            return DiffJsonData.NULL();
        }
        //转String 来做
        Map<String, Object> oldMap = JacksonUtil.jsonToMap(srcJson, String.class, Object.class);
        Map<String, Object> newMap = JacksonUtil.jsonToMap(tarJson, String.class, Object.class);

        // 用于存放差异的Map
        Map<String, Object> diffMap = new HashMap<>();

        // 2. 合并两个map的所有key，方便一次性遍历
        Set<String> allKeys = new HashSet<>(oldMap.keySet());
        allKeys.addAll(newMap.keySet());
        allKeys.removeAll(IGNORE_KEYS);

        // 3. 遍历所有key进行比较
        for (String key : allKeys) {
            Object oldValue = oldMap.get(key);
            Object newValue = newMap.get(key);
            // 使用Objects.equals可以安全地处理null值
            if (!Objects.equals(oldValue, newValue)) {
                // 如果值不相同，则记录新值。
                // 如果newValue为null，表示该字段在新JSON中被删除。
                diffMap.put(key, oldValue);
            }
        }
        if(CollectionUtil.isEmpty(diffMap)){
            return DiffJsonData.makeNormal();
        }
        return DiffJsonData.makeEdit(diffMap);

    }

    /**
     * 合并COPY 属性
     * @param source
     * @param target
     */
    public  static void  mergeCopyProperties (Object source, Object target){
        BeanUtil.copyProperties(source, target,
                CopyOptions.create().setIgnoreNullValue(true));
    }




    public static void main(String[] args) {

        BProjects existingProject = new BProjects();
        existingProject.setProjectName("projectName");
        existingProject.setCustomerName("setCustomerName");

        BProjects existingProject1 = new BProjects();
        existingProject1.setProjectName("projectName2");

        ServiceUtil.mergeCopyProperties(existingProject1, existingProject);

        System.out.println(existingProject);

    }


}
