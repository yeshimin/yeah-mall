package com.yeshimin.yeahboot.service;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MallCsvWriterTest {

    @Test
    void writesBomCrlfEscapingAndFormulaProtection() throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (MallCsvWriter writer = new MallCsvWriter(output)) {
            writer.writeRow("=SUM(A1)", " +1", "text,with\"quote\"", "line\r\nbreak", new BigDecimal("-1.25"));
        }
        String text = new String(output.toByteArray(), StandardCharsets.UTF_8);
        assertTrue(text.startsWith("\ufeff"));
        assertTrue(text.endsWith("\r\n"));
        assertTrue(text.startsWith("\ufeff'=SUM(A1),' +1,"));
        assertTrue(text.contains("\"text,with\"\"quote\"\"\""));
        assertTrue(text.contains("\"line\r\nbreak\""));
        assertTrue(text.contains("-1.25"));
        assertTrue(MallCsvWriter.contentDisposition("订单.csv").contains("filename*=UTF-8''"));
    }
}
