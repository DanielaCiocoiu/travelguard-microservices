package com.travelguard.service.policy;

import com.travelguard.model.Policy;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFFont;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDateTime;
import java.util.List;

public class PolicyExcel {
    private static final String[] HEADERs = {"Id", "Eligibility", "Validity", "Type", "BenefitAndLimit", "Price", "issueDate", "lastDayCoveragePeriod"};
    private static final String SHEET = "Travel insurance policies";
    static final String DATE_FORMAT = "yyyy-mm-dd";

    public ByteArrayInputStream tutorialsToExcel(List<Policy> policiesList) {

        // Workbook nou, gol: nu citim nimic, doar scriem
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet(SHEET);

            Row headerRow = sheet.createRow(0);

            CellStyle headerStyle = workbook.createCellStyle();
            headerStyle.setFillForegroundColor(IndexedColors.LIGHT_GREEN.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            XSSFFont font = (XSSFFont) workbook.createFont();
            font.setFontName("Arial");
            font.setFontHeightInPoints((short) 13);
            font.setBold(true);
            headerStyle.setFont(font);

            for (int col = 0; col < HEADERs.length; col++) {
                Cell cell = headerRow.createCell(col);
                cell.setCellValue(HEADERs[col]);
                cell.setCellStyle(headerStyle);
            }

            // Un singur stil de dată pentru tot fișierul (limita xlsx: ~64.000 de stiluri).
            // getFormat(...) întoarce doar indexul formatului (short), nu un CellStyle.
            CellStyle dateStyle = workbook.createCellStyle();
            dateStyle.setDataFormat(workbook.getCreationHelper().createDataFormat().getFormat(DATE_FORMAT));

            int rowIdx = 1;
            for (Policy policy : policiesList) {
                Row row = sheet.createRow(rowIdx++);
                row.createCell(0).setCellValue(policy.getId());
                row.createCell(1).setCellValue(policy.getEligibility());
                row.createCell(2).setCellValue(policy.isValidity());
                row.createCell(3).setCellValue(policy.getType().toString());
                row.createCell(4).setCellValue(policy.getBenefitAndLimit().toString());
                row.createCell(5).setCellValue(policy.getPrice());
                writeDate(row, 6, policy.getIssueDate(), dateStyle);
                writeDate(row, 7, policy.getLastDayCoveragePeriod(), dateStyle);
            }

            workbook.write(out);
            return new ByteArrayInputStream(out.toByteArray());
        } catch (IOException e) {
            // păstrăm cauza (înainte se pierdea, rămânea doar mesajul)
            throw new UncheckedIOException("Fail to export data to Excel file", e);
        }
    }

    /** Dată reală (sortabilă în Excel), cu format. Null imposibil: coloanele sunt NOT NULL în V1 + @NotNull pe entitate. */
    private static void writeDate(Row row, int col, LocalDateTime value, CellStyle dateStyle) {
        Cell cell = row.createCell(col);
        cell.setCellValue(value);
        cell.setCellStyle(dateStyle);
    }
}
