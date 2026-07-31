package com.ruanzh.base.util;

import cn.hutool.poi.excel.ExcelUtil;
import cn.hutool.poi.excel.ExcelWriter;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * Excel 导出工具类
 * 基于 Hutool ExcelUtil + Apache POI，将实体列表导出为 .xlsx 文件下载
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
public class ExcelExportUtil {

    /**
     * 导出 Excel 并写入 HttpServletResponse 供前端下载
     *
     * @param dataList       实体数据列表
     * @param fieldHeaderMap 字段名 → 列标题 映射（控制列顺序与标题）
     * @param sheetName      Sheet 名称（同时作为下载文件名）
     * @param response       HTTP 响应
     * @param <T>            实体类型
     */
    public static <T> void export(List<T> dataList,
                                  Map<String, String> fieldHeaderMap,
                                  String sheetName,
                                  HttpServletResponse response) {
        // 创建 xlsx 写入器
        ExcelWriter writer = ExcelUtil.getWriter(true);

        // 设置字段别名（字段名 → 表头显示名称）
        writer.setOnlyAlias(true);
        for (Map.Entry<String, String> entry : fieldHeaderMap.entrySet()) {
            writer.addHeaderAlias(entry.getKey(), entry.getValue());
        }

        // 写入数据（含表头行）
        writer.write(dataList, true);

        // 自适应列宽
        writer.autoSizeColumnAll();

        // 设置响应头
        String encodedFilename = URLEncoder.encode(sheetName + ".xlsx", StandardCharsets.UTF_8)
                .replace("+", "%20");
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + encodedFilename);

        try (OutputStream out = response.getOutputStream()) {
            writer.flush(out);
        } catch (IOException e) {
            log.error("导出 Excel 流出错: sheetName={}", sheetName, e);
            throw new RuntimeException("导出Excel失败", e);
        } finally {
            writer.close();
        }
    }
}
