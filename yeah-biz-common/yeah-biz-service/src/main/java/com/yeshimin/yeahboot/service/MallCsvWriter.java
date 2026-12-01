package com.yeshimin.yeahboot.service;

import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * YeahMall 业务 CSV 导出基础工具。调用方负责分批查询，不缓存全量结果。
 */
public final class MallCsvWriter implements AutoCloseable {

    private static final int MAX_BATCH_SIZE = 500;
    private final Writer writer;

    public MallCsvWriter(OutputStream output) {
        this.writer = new OutputStreamWriter(output, StandardCharsets.UTF_8);
        try {
            this.writer.write('\ufeff');
        } catch (IOException e) {
            throw new IllegalStateException("无法写入 CSV BOM", e);
        }
    }

    public static int maxBatchSize() {
        return MAX_BATCH_SIZE;
    }

    public void writeRow(Object... cells) throws IOException {
        for (int i = 0; i < cells.length; i++) {
            if (i > 0) {
                this.writer.write(',');
            }
            this.writer.write(escape(cells[i]));
        }
        this.writer.write("\r\n");
    }

    public void flush() throws IOException {
        this.writer.flush();
    }

    @Override
    public void close() throws IOException {
        this.writer.close();
    }

    /** RFC 5987 文件名，同时保留 ASCII 回退名。 */
    public static String contentDisposition(String filename) {
        String fallback = filename == null ? "export" : filename.replaceAll("[^\\x20-\\x7E]", "_");
        fallback = fallback.replace("\"", "_").replace("\\", "_");
        try {
            String encoded = URLEncoder.encode(filename == null ? fallback : filename, StandardCharsets.UTF_8.name())
                    .replace("+", "%20");
            return "attachment; filename=\"" + fallback + "\"; filename*=UTF-8''" + encoded;
        } catch (java.io.UnsupportedEncodingException e) {
            throw new IllegalStateException("UTF-8 编码不可用", e);
        }
    }

    static String escape(Object value) {
        if (value == null) {
            return "";
        }
        String text;
        if (value instanceof BigDecimal) {
            text = ((BigDecimal) value).toPlainString();
        } else if (value instanceof Number) {
            text = value.toString();
        } else {
            text = safeText(value.toString());
        }
        if (text.indexOf(',') >= 0 || text.indexOf('"') >= 0 || text.indexOf('\r') >= 0
                || text.indexOf('\n') >= 0) {
            return "\"" + text.replace("\"", "\"\"") + "\"";
        }
        return text;
    }

    static String safeText(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        int index = 0;
        // 前导空白和控制字符可能让表格软件仍按公式执行。
        while (index < value.length() && (Character.isWhitespace(value.charAt(index))
                || Character.isISOControl(value.charAt(index)))) {
            index++;
        }
        if (index >= value.length()) {
            return value;
        }
        char first = value.charAt(index);
        return first == '=' || first == '+' || first == '-' || first == '@'
                ? "'" + value : value;
    }
}
