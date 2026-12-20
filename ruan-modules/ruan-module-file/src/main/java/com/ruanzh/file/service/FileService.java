package com.ruanzh.file.service;
import java.util.UUID;

import com.mybatisflex.core.paginate.Page;
import com.ruanzh.file.entity.SysFile;
import com.ruanzh.file.entity.dto.FileQueryDto;
import com.ruanzh.file.entity.dto.PendingUpload;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.List;

/**
 * 文件存储服务 - 处理文件的上传、下载、删除等纯存储操作
 */
public interface FileService {

    /**
     * 准备上传：校验、MD5、去重与对象存储上传（网络 I/O），不写任何 DB 记录，不带事务。
     * 返回的 PendingUpload 交给事务编排层落库，避免网络 I/O 占用数据库连接。
     */
    PendingUpload prepareUpload(MultipartFile file, UUID configId, String customPath);

    /**
     * 根据 fileId 下载文件
     */
    InputStream download(UUID fileId);

    /**
     * 根据 fileId 获取文件信息
     */
    SysFile getFileInfo(UUID fileId);

    /**
     * 删除文件（减少引用计数，引用为 0 时删除物理文件）
     */
    void deleteFile(UUID fileId);

    /**
     * 批量删除文件
     */
    void batchDelete(List<UUID> fileIds);

    /**
     * 增加引用计数
     */
    void incrementRef(UUID fileId);

    /**
     * 根据 MD5 查找已存在的文件
     */
    SysFile findByMd5(String md5);

    /**
     * 分页查询文件列表
     */
    Page<SysFile> page(FileQueryDto dto);

    /**
     * 清理引用计数为 0 的孤立文件
     */
    int cleanOrphanFiles();
}
