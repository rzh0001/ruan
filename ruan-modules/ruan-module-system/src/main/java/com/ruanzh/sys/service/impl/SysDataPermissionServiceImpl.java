package com.ruanzh.sys.service.impl;

import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.ruanzh.sys.entity.SysDataPermission;
import com.ruanzh.sys.dao.SysDataPermissionMapper;
import com.ruanzh.sys.service.SysDataPermissionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 数据权限表 服务层实现
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysDataPermissionServiceImpl extends ServiceImpl<SysDataPermissionMapper, SysDataPermission> implements SysDataPermissionService {

    private final SysDataPermissionMapper sysDataPermissionMapper;

    @Override
    @Transactional
    public void assignDataPermission(Long accountId, String dataType, Long dataId, Integer permissionType) {
        // 检查是否已存在相同的权限分配
        QueryWrapper existQuery = QueryWrapper.create()
                .where(SysDataPermission::getAccountId).eq(accountId)
                .and(SysDataPermission::getDataType).eq(dataType)
                .and(SysDataPermission::getDataId).eq(dataId)
                .and(SysDataPermission::getStatus).eq(1);

        SysDataPermission existing = getOne(existQuery);
        if (existing != null) {
            // 更新现有权限
            existing.setPermissionType(permissionType);
            existing.setUpdated(LocalDateTime.now());
            updateById(existing);
        } else {
            // 创建新权限
            SysDataPermission dataPermission = new SysDataPermission();
            dataPermission.setAccountId(accountId);
            dataPermission.setDataType(dataType);
            dataPermission.setDataId(dataId);
            dataPermission.setPermissionType(permissionType);
            dataPermission.setStatus(1);
            dataPermission.setCreated(LocalDateTime.now());
            dataPermission.setUpdated(LocalDateTime.now());
            
            save(dataPermission);
        }

        log.info("分配数据权限: accountId={}, dataType={}, dataId={}, permissionType={}", 
                accountId, dataType, dataId, permissionType);
    }

    @Override
    @Transactional
    public void revokeDataPermission(Long accountId, String dataType, Long dataId) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(SysDataPermission::getAccountId).eq(accountId)
                .and(SysDataPermission::getDataType).eq(dataType)
                .and(SysDataPermission::getDataId).eq(dataId)
                .and(SysDataPermission::getStatus).eq(1);

        SysDataPermission dataPermission = getOne(queryWrapper);
        if (dataPermission != null) {
            dataPermission.setStatus(0);
            dataPermission.setUpdated(LocalDateTime.now());
            updateById(dataPermission);

            log.info("回收数据权限: accountId={}, dataType={}, dataId={}", accountId, dataType, dataId);
        }
    }

    @Override
    public List<SysDataPermission> getAccountDataPermissions(Long accountId, String dataType) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(SysDataPermission::getAccountId).eq(accountId)
                .and(SysDataPermission::getDataType).eq(dataType)
                .and(SysDataPermission::getStatus).eq(1)
                .orderBy(SysDataPermission::getCreated).desc();

        return list(queryWrapper);
    }

    @Override
    @Transactional
    public void batchAssignPermission(List<Long> accountIds, String dataType, Long dataId, Integer permissionType) {
        if (accountIds == null || accountIds.isEmpty()) {
            return;
        }

        List<SysDataPermission> dataPermissions = accountIds.stream()
                .map(accountId -> {
                    SysDataPermission dataPermission = new SysDataPermission();
                    dataPermission.setAccountId(accountId);
                    dataPermission.setDataType(dataType);
                    dataPermission.setDataId(dataId);
                    dataPermission.setPermissionType(permissionType);
                    dataPermission.setStatus(1);
                    dataPermission.setCreated(LocalDateTime.now());
                    dataPermission.setUpdated(LocalDateTime.now());
                    return dataPermission;
                })
                .collect(Collectors.toList());

        saveBatch(dataPermissions);

        log.info("批量分配数据权限: accountIds={}, dataType={}, dataId={}, permissionType={}", 
                accountIds, dataType, dataId, permissionType);
    }

    @Override
    public boolean hasDataPermission(Long accountId, String dataType, Long dataId) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(SysDataPermission::getAccountId).eq(accountId)
                .and(SysDataPermission::getDataType).eq(dataType)
                .and(SysDataPermission::getDataId).eq(dataId)
                .and(SysDataPermission::getStatus).eq(1);

        return count(queryWrapper) > 0;
    }

    @Override
    public List<Long> getAccessibleDataIds(Long accountId, String dataType) {
        return sysDataPermissionMapper.selectAccessibleDataIds(accountId, dataType);
    }

    @Override
    public List<SysDataPermission> getPermissionHistory(String dataType, Long dataId) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(SysDataPermission::getDataType).eq(dataType)
                .and(SysDataPermission::getDataId).eq(dataId)
                .orderBy(SysDataPermission::getCreated).desc();

        return list(queryWrapper);
    }

    @Override
    @Transactional
    public void clearAccountDataPermissions(Long accountId) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(SysDataPermission::getAccountId).eq(accountId)
                .and(SysDataPermission::getStatus).eq(1);

        List<SysDataPermission> userPermissions = list(queryWrapper);
        
        if (!userPermissions.isEmpty()) {
            for (SysDataPermission permission : userPermissions) {
                permission.setStatus(0);
                permission.setUpdated(LocalDateTime.now());
            }
            
            updateBatch(userPermissions);
            
            log.info("清理账户数据权限: accountId={}, 共{}条", accountId, userPermissions.size());
        }
    }
}