package com.example.roster.service;

import com.example.roster.model.PublicHolidayExcel;

import org.apache.poi.ss.usermodel.*;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import jakarta.annotation.PostConstruct;

import java.io.*;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class HolidayExcelService {

    private final List<PublicHolidayExcel> holidays =
        new ArrayList<>();

    private final String UPLOAD_DIR =
        "uploads/";

    private final String FILE_NAME =
        "public-holiday.xlsx";

    // ===== AUTO LOAD ON BACKEND START =====
    @PostConstruct
    public void init() {

        try {

            File file =
                new File(
                    UPLOAD_DIR + FILE_NAME
                );

            if (file.exists()) {

                loadExcel(file);
            }

        } catch (Exception e) {

            e.printStackTrace();
        }
    }

    // ===== UPLOAD EXCEL =====
    public void uploadExcel(
        MultipartFile multipartFile
    ) throws Exception {

        File dir =
            new File(UPLOAD_DIR);

        if (!dir.exists()) {

            dir.mkdirs();
        }

        Path path =
            Paths.get(
                UPLOAD_DIR + FILE_NAME
            );

        Files.copy(
            multipartFile.getInputStream(),
            path,
            StandardCopyOption.REPLACE_EXISTING
        );

        loadExcel(path.toFile());
    }

    // ===== LOAD EXCEL =====
    private void loadExcel(
        File file
    ) throws Exception {

        holidays.clear();

        InputStream input =
            new FileInputStream(file);

        Workbook workbook =
            WorkbookFactory.create(input);

        Sheet sheet =
            workbook.getSheetAt(0);

        for (int i = 1; i <= sheet.getLastRowNum(); i++) {

            Row row =
                sheet.getRow(i);

            if (row == null) continue;

            Cell dateCell =
                row.getCell(0);

            Cell holidayCell =
                row.getCell(2);

            if (
                dateCell == null
                    ||
                    dateCell.toString()
                        .trim()
                        .isEmpty()
            ) {

                continue;
            }

            LocalDate date;

            // ===== REAL EXCEL DATE =====
            if (
                dateCell.getCellType()
                    == CellType.NUMERIC
            ) {

                date =
                    dateCell
                        .getLocalDateTimeCellValue()
                        .toLocalDate();
            }

            // ===== STRING DATE =====
            else {

                String rawDate =
                    dateCell
                        .toString()
                        .trim();

                rawDate =
                    rawDate.replace("/", "-");

                String[] parts =
                    rawDate.split("-");

                int day =
                    Integer.parseInt(parts[0]);

                int month =
                    Integer.parseInt(parts[1]);

                int year =
                    Integer.parseInt(parts[2]);

                date =
                    LocalDate.of(
                        year,
                        month,
                        day
                    );
            }

            PublicHolidayExcel holiday =
                new PublicHolidayExcel();

            holiday.setDate(
                date.getDayOfMonth()
            );

            holiday.setMonth(
                date.getMonthValue()
            );

            holiday.setYear(
                date.getYear()
            );

            holiday.setHolidayName(
                holidayCell == null
                    ? ""
                    : holidayCell.toString()
            );

            holidays.add(holiday);
            System.out.println(
                "Loaded Holiday -> "
                    + holiday.getDate()
                    + "/"
                    + holiday.getMonth()
                    + "/"
                    + holiday.getYear()
                    + " : "
                    + holiday.getHolidayName()
            );
        }

        workbook.close();
    }

    // ===== GET HOLIDAYS =====
    public List<PublicHolidayExcel>
    getHolidaysByMonthYear(
        int month,
        int year
    ) {

        return holidays.stream()
            .filter(h ->
                h.getMonth() == month
                    &&
                    h.getYear() == year
            )
            .toList();
    }

    // ===== CHECK FILE EXISTS =====
    public boolean fileExists() {

        File file =
            new File(
                UPLOAD_DIR + FILE_NAME
            );

        return file.exists();
    }

    // ===== DELETE FILE =====
    public void deleteFile() {

        File file =
            new File(
                UPLOAD_DIR + FILE_NAME
            );

        if (file.exists()) {

            file.delete();
        }

        holidays.clear();
    }
}
