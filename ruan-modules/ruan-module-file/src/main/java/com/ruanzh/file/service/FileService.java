package com.ruanzh.file.service;
import java.util.UUID;

import com.mybatisflex.core.paginate.Page;
import com.ruanzh.file.entity.SysFile;
import com.ruanzh.file.entity.dto.FileQueryDto;
import com.ruanzh.file.entity.vo.FileUploadVO;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.List;

/**
 * 文件存储服务 - 处理文件的上传、下载、删除等纯存储操作
 */
public interface FileService {

    /**
     * 上传文件
     *
     * @param file      上传的文件
     * @param configId  存储配置 ID（null 则使用默认配置）
     * @return 上传结果
     */
    FileUploadVO upload(MultipartFile file, UUID configId);

    /**
     * 上传文件（指定路径）
     */
    FileUploadVO upload(MultipartFile file, UUID configId, String customPath);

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
