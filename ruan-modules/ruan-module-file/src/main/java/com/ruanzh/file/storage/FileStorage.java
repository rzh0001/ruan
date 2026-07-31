package com.ruanzh.file.storage;

import com.ruanzh.file.entity.SysFileConfig;

import java.io.InputStream;

/**
 * 文件存储策略接口
 */
public interface FileStorage {

    /**
     * 上传文件
     *
     * @param inputStream 文件输入流
     * @param relativePath 相对路径（含文件名）
     * @param config       存储配置
     * @return 可访问的 URL
     */
    String upload(InputStream inputStream, String relativePath, SysFileConfig config);

    /**
     * 下载文件
     *
     * @param relativePath 相对路径
     * @param config       存储配置
     * @return 文件输入流
     */
    InputStream download(String relativePath, SysFileConfig config);

    /**
     * 删除文件
     *
     * @param relativePath 相对路径
     * @param config       存储配置
     * @return 是否成功
     */
    boolean delete(String relativePath, SysFileConfig config);

    /**
     * 判断文件是否存在
     */
    boolean exists(String relativePath, SysFileConfig config);

    /**
     * 获取文件访问 URL
     */
    String getUrl(String relativePath, SysFileConfig config);

    /**
     * 当前存储类型
     */
    String storageType();
}
