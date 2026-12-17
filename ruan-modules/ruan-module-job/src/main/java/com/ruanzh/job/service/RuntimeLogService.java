package com.ruanzh.job.service;

import java.util.List;

import com.ruanzh.job.entity.vo.RuntimeLogFileVO;
import com.ruanzh.job.entity.vo.RuntimeLogVO;

/**
 * 定时任务运行日志读取服务。
 *
 * @author ruanzh
 * @since 1.0
 */
public interface RuntimeLogService {

    /**
     * 列出最近 7 天内可读的日志文件（活动文件与归档文件）。
     *
     * @return 按时间倒序的文件摘要
     */
    List<RuntimeLogFileVO> listFiles();

    /**
     * 读取指定日志文件内容，敏感信息脱敏后返回。
     *
     * @param fileName  日志文件名（仅允许配置目录内的合法名称）
     * @param keyword   关键字过滤
     * @param jobName   任务名过滤
     * @param traceId   链路追踪编号过滤（精确匹配）
     * @param lineLimit 最大返回行数
     * @param offset    起始字节偏移，历史模式传 null
     * @return 日志正文与增量偏移
     */
    RuntimeLogVO read(String fileName, String keyword, String jobName, String traceId,
                      Integer lineLimit, Long offset);
}
