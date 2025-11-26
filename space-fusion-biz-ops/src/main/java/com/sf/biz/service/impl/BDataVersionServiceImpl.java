package com.sf.biz.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.dto.version.DataVersionQueryDTO;
import com.sf.biz.model.entity.BDataVersion;
import com.sf.biz.dao.mapper.BDataVersionMapper;
import com.sf.biz.model.vo.version.DataVersionQueryVO;
import com.sf.biz.service.IBDataVersionService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.biz.util.ServiceUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-10-21
 */
@Slf4j
@Service
public class BDataVersionServiceImpl extends ServiceImpl<BDataVersionMapper, BDataVersion> implements IBDataVersionService {

    @Autowired
    private BDataVersionMapper dataVersionMapper;

    @Override
    public void removeData(String tableName, Long dataId) {
        dataVersionMapper.removeData(tableName,dataId);
    }

    @Override
    public void rollbackData(Long versionId,String tableName, Long dataId, Map<String, Object> changeDataMap) {
        dataVersionMapper.resetDataVersion(versionId,tableName,dataId);
        // 示例：将Map中的 key/value 转换为 SQL 的表字段和值
        // 如：changeDataMap.put("cloIdx","1"); 目标生成：clo_idx = '1'
        StringBuilder setSql = new StringBuilder();

        changeDataMap.keySet().stream().forEach(key->{
            String column = humpToUnderline(key);
            String value = String.valueOf(changeDataMap.get(key));
            if (!setSql.isEmpty()) {
                setSql.append(", ");
            }
            setSql.append(column).append(" = '").append(value).append("'");
        });
        // 构建最终 SQL: UPDATE tableName SET ... WHERE id = ?
        String sql = String.format("UPDATE %s SET %s WHERE id = %d", tableName, setSql, dataId);
        log.info("rollbackData ==>> {}",sql);
        // 实际执行 SQL（你可根据业务场景选择，建议调用 Mapper 层封装执行，为了演示直接调 Mapper）
        dataVersionMapper.executeUpdateSql(sql);
    }

    @Override
    public BDataVersion getLast(Long dataId) {
        return dataVersionMapper.getLast(dataId);
    }

    @Override
    public Page<DataVersionQueryVO> listPage(DataVersionQueryDTO queryDTO) {
        return dataVersionMapper.listPage(queryDTO);
    }

    @Override
    public DataVersionQueryVO detail(Long dataId) {
        return dataVersionMapper.detail(dataId);
    }

    // 驼峰转下划线
    private String humpToUnderline(String param){
        if (param == null || param.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder(param.length());
        for (int i = 0; i < param.length(); i++) {
            char c = param.charAt(i);
            if (Character.isUpperCase(c)) {
                sb.append("_");
                sb.append(Character.toLowerCase(c));
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}
