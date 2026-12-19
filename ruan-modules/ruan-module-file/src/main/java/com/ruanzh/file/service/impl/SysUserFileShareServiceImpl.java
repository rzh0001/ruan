package com.ruanzh.file.service.impl;

import com.ruanzh.util.PageUtils;
import com.ruanzh.util.SaTokenUtils;
import java.util.UUID;

import cn.dev33.satoken.stp.StpUtil;
import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.update.UpdateChain;
import com.ruanzh.ErrorCode;
import com.ruanzh.base.BaseServiceImpl;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.constant.Constants;
import com.ruanzh.file.entity.SysFile;
import com.ruanzh.file.entity.SysUserFile;
import com.ruanzh.file.entity.SysUserFileShare;
import com.ruanzh.file.entity.dto.ShareQueryDto;
import com.ruanzh.file.entity.vo.ShareListVO;
import com.ruanzh.file.mapper.SysFileMapper;
import com.ruanzh.file.mapper.SysUserFileShareMapper;
import com.ruanzh.util.PasswordUtil;
import com.ruanzh.web.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.ruanzh.file.entity.table.SysFileTableDef.SYS_FILE;
import static com.ruanzh.file.entity.table.SysUserFileShareTableDef.SYS_USER_FILE_SHARE;

/**
 * 用户文件分享 服务层实现
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
public class SysUserFileShareServiceImpl extends BaseServiceImpl<SysUserFileShareMapper, SysUserFileShare> {

    private final SysUserFileServiceImpl userFileService;
    private final SysFileMapper sysFileMapper;

    public SysUserFileShareServiceImpl(SysUserFileServiceImpl userFileService,
                                       SysFileMapper sysFileMapper) {
        this.userFileService = userFileService;
        this.sysFileMapper = sysFileMapper;
    }

    @Override
    public SysUserFileShare createCheck(SysUserFileShare entity) {
        log.debug("执行创建前检查: {}", entity);

        UUID userId = SaTokenUtils.getLoginIdAsUuid();
        SysUserFile uf = userFileService.getUserFileByFileId(entity.getFileId(), userId);
        if (uf == null) {
            throw new BusinessException(ErrorCode.DATA_NOT_FOUND, "文件记录不存在");
        }

        entity.setUserFileId(uf.getId());
        entity.setFileId(uf.getFileId());
        entity.setShareCode(generateShareCode());
        entity.setDownloadCount(0);
        entity.setStatus(1);

        // 访问密码只存 BCrypt 哈希，绝不落明文（历史明文由 PublicFileQueryService 校验成功后升级）
        if (entity.getPassword() != null) {
            if (entity.getPassword().isBlank()) {
                entity.setPassword(null);
            } else {
                entity.setPassword(PasswordUtil.encryptPassword(entity.getPassword()));
            }
        }

        // 记录分享人昵称
        try {
            LoginAccount loginAccount = (LoginAccount) StpUtil.getSession().get(Constants.LOGIN_USER_KEY);
            if (loginAccount != null) {
                entity.setSharerNickname(loginAccount.getNickname());
            }
        } catch (Exception e) {
            log.warn("获取分享人昵称失败", e);
        }

        return entity;
    }

    @Override
    public SysUserFileShare deleteCheck(java.io.Serializable id) {
        log.debug("执行删除前检查: id={}", id);

        SysUserFileShare entity = getById(id);
        if (entity == null) {
            throw new BusinessException(ErrorCode.DATA_NOT_FOUND, "分享不存在，无法删除，ID: " + id);
        }

        UUID userId = SaTokenUtils.getLoginIdAsUuid();
        userFileService.getOwnedUserFile(entity.getUserFileId(), userId);

        return entity;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteEntity(java.io.Serializable id) {
        SysUserFileShare entity = deleteCheck(id);
        entity.setStatus(0);
        updateById(entity);
        deleteSuccess(entity);
        return true;
    }

    /**
     * 我的分享列表（联表查询文件名等）
     */
    public Page<ShareListVO> pageMyShares(ShareQueryDto query) {
        UUID userId = SaTokenUtils.getLoginIdAsUuid();
        QueryWrapper qw = QueryWrapper.create()
                .where(SYS_USER_FILE_SHARE.CREATED_BY.eq(userId))
                .orderBy(SYS_USER_FILE_SHARE.ID.desc());
        Page<SysUserFileShare> sharePage = page(PageUtils.of(query.getPageNum(), query.getPageSize()), qw);

        // 批量查询文件信息
        List<UUID> fileIds = sharePage.getRecords().stream()
                .map(SysUserFileShare::getFileId)
                .distinct()
                .toList();
        Map<UUID, SysFile> fileMap = fileIds.isEmpty() ? Map.of()
                : sysFileMapper.selectListByIds(fileIds)
                .stream().collect(Collectors.toMap(SysFile::getId, Function.identity()));

        // 组装 VO
        List<ShareListVO> voList = sharePage.getRecords().stream().map(share -> {
            ShareListVO vo = new ShareListVO();
            vo.setId(share.getId());
            vo.setFileId(share.getFileId());
            vo.setShareType(share.getShareType());
            vo.setShareCode(share.getShareCode());
            vo.setExpireAt(share.getExpireAt());
            vo.setDownloadLimit(share.getDownloadLimit());
            vo.setDownloadCount(share.getDownloadCount());
            vo.setSharerNickname(share.getSharerNickname());
            vo.setRemark(share.getRemark());
            vo.setStatus(share.getStatus());
            vo.setCreated(share.getCreated());

            SysFile file = fileMap.get(share.getFileId());
            if (file != null) {
                vo.setFileName(file.getFileName());
                vo.setFileSize(file.getFileSize());
                vo.setExtension(file.getExtension());
                vo.setMimeType(file.getMimeType());
            }
            return vo;
        }).toList();

        Page<ShareListVO> result = PageUtils.of(query.getPageNum(), query.getPageSize());
        result.setRecords(voList);
        result.setTotalPage(sharePage.getTotalPage());
        result.setTotalRow(sharePage.getTotalRow());
        return result;
    }

    /**
     * 通过分享码查询（公开访问用）
     */
    public SysUserFileShare getByShareCode(String shareCode) {
        return getOne(
                QueryWrapper.create()
                        .where(SYS_USER_FILE_SHARE.SHARE_CODE.eq(shareCode))
                        .and(SYS_USER_FILE_SHARE.STATUS.eq(1)));
    }

    /**
     * 批量检查哪些用户文件有活跃分享
     * @param userFileIds 用户文件 ID 列表
     * @return 有活跃分享的 userFileId 集合
     */
    public Set<UUID> getSharedUserFileIds(List<UUID> userFileIds) {
        if (userFileIds == null || userFileIds.isEmpty()) return Set.of();
        List<SysUserFileShare> shares = list(
                QueryWrapper.create()
                        .where(SYS_USER_FILE_SHARE.USER_FILE_ID.in(userFileIds))
                        .and(SYS_USER_FILE_SHARE.STATUS.eq(1)));
        return shares.stream().map(SysUserFileShare::getUserFileId).collect(Collectors.toSet());
    }

    /**
     * 历史明文分享密码校验通过后升级为 BCrypt 哈希（只更新 password 列，不动下载计数等其他字段）。
     *
     * @param shareId      分享ID
     * @param hashedPassword 新的 BCrypt 哈希
     */
    @Transactional(rollbackFor = Exception.class)
    public void upgradeLegacyPasswordHash(UUID shareId, String hashedPassword) {
        if (shareId == null || hashedPassword == null) {
            return;
        }
        com.mybatisflex.core.update.UpdateChain.of(SysUserFileShare.class)
                .set(SysUserFileShare::getPassword, hashedPassword)
                .where(SysUserFileShare::getId).eq(shareId)
                .update();
        log.info("历史明文分享密码已升级为 BCrypt 哈希: shareId={}", shareId);
    }

    /**
     * 校验并消费一次下载。
     *
     * <p>不能把事务外查出的 {@code share} 快照整体回写（{@code updateById} 全字段）：
     * 并发下会互相覆盖、复活已撤销分享、并因 {@code @Version} 乐观锁抛 500。
     * 这里改为单条条件原子 UPDATE，只在「仍有效 + 未达上限」时自增计数，按影响行数判断成败：
     * 0 行说明并发下已被抢先达到上限或分享已撤销/不存在，统一拒绝。</p>
     */
    @Transactional(rollbackFor = Exception.class)
    public void consumeDownload(SysUserFileShare share) {
        if (share == null || share.getId() == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "分享不存在或已失效");
        }
        boolean updated = UpdateChain.of(SysUserFileShare.class)
                .setRaw(SysUserFileShare::getDownloadCount, SYS_USER_FILE_SHARE.DOWNLOAD_COUNT.add(1))
                .setRaw(SysUserFileShare::getVersion, SYS_USER_FILE_SHARE.VERSION.add(1))
                .where(SYS_USER_FILE_SHARE.ID.eq(share.getId()))
                .and(SYS_USER_FILE_SHARE.STATUS.eq(1))
                .and(SYS_USER_FILE_SHARE.DOWNLOAD_LIMIT.eq(0)
                        .or(SYS_USER_FILE_SHARE.DOWNLOAD_COUNT.lt(SYS_USER_FILE_SHARE.DOWNLOAD_LIMIT)))
                .update();
        if (!updated) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "下载次数已达上限或分享已失效");
        }
        // 仅用于同一请求内后续读取展示；数据库以原子 UPDATE 结果为准
        share.setDownloadCount(share.getDownloadCount() == null ? 1 : share.getDownloadCount() + 1);
    }

    private String generateShareCode() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 16);
    }
}
