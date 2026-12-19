package com.yanzihao.hrms.service;

import com.opencsv.CSVReader;
import com.opencsv.CSVReaderBuilder;
import com.opencsv.CSVParserBuilder;
import com.yanzihao.hrms.common.BusinessException;
import com.yanzihao.hrms.dto.CsvEmployeeRow;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Component
public class CsvEmployeeParser {

    private static final List<String> REQUIRED_COLUMNS = List.of("employeeno", "name", "deptcode");

    public List<CsvEmployeeRow> parse(InputStream inputStream) {
        try (CSVReader reader = new CSVReaderBuilder(new InputStreamReader(inputStream, StandardCharsets.UTF_8))
                .withCSVParser(new CSVParserBuilder()
                        .withSeparator(',')
                        .withIgnoreLeadingWhiteSpace(true)
                        .build())
                .build()) {
            String[] header = reader.readNext();
            if (header == null) {
                throw new BusinessException(400, "CSV 文件为空");
            }
            Map<String, Integer> columns = new HashMap<>();
            for (int i = 0; i < header.length; i++) {
                String name = header[i].replace("\uFEFF", "").trim()
                        .replace("_", "").toLowerCase(Locale.ROOT);
                columns.put(name, i);
            }
            for (String required : REQUIRED_COLUMNS) {
                if (!columns.containsKey(required)) {
                    throw new BusinessException(400, "CSV 缺少列: " + required);
                }
            }

            List<CsvEmployeeRow> rows = new ArrayList<>();
            String[] row;
            int rowNo = 0;
            while ((row = reader.readNext()) != null) {
                rowNo++;
                if (Arrays.stream(row).allMatch(value -> value == null || value.isBlank())) {
                    continue;
                }
                rows.add(new CsvEmployeeRow(
                        rowNo,
                        value(row, columns, "employeeno"),
                        value(row, columns, "name"),
                        value(row, columns, "deptcode"),
                        value(row, columns, "position"),
                        value(row, columns, "email"),
                        value(row, columns, "mobile"),
                        value(row, columns, "status"),
                        value(row, columns, "hiredate"),
                        truncate(String.join(",", row), 1000)
                ));
            }
            if (rows.isEmpty()) {
                throw new BusinessException(400, "CSV 没有数据行");
            }
            return rows;
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException(400, "CSV 解析失败: " + ex.getMessage());
        }
    }

    private String value(String[] row, Map<String, Integer> columns, String key) {
        Integer index = columns.get(key);
        if (index == null || index >= row.length) {
            return null;
        }
        String value = row[index];
        return value == null ? null : value.trim();
    }

    private String truncate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }
}
