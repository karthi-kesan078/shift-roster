package com.example.roster.controller;

import com.example.roster.model.PublicHolidayExcel;
import com.example.roster.service.HolidayExcelService;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/holiday-excel")
@CrossOrigin(origins = "*")
public class HolidayExcelController {

    private final HolidayExcelService service;

    public HolidayExcelController(
        HolidayExcelService service
    ) {

        this.service = service;
    }

    @PostMapping("/upload")
    public String uploadExcel(
        @RequestParam("file")
        MultipartFile file
    ) {

        try {

            service.uploadExcel(file);

            return "Holiday Excel Uploaded";

        } catch (Exception e) {

            e.printStackTrace();

            return "Upload Failed";
        }
    }

    @GetMapping("/{month}/{year}")
    public List<PublicHolidayExcel>
    getHolidays(
        @PathVariable int month,
        @PathVariable int year
    ) {

        return service
            .getHolidaysByMonthYear(
                month,
                year
            );
    }

    // ===== CHECK EXISTENCE =====
    @GetMapping("/exists")
    public String fileExists() {

        if (service.fileExists()) {

            return "public-holiday.xlsx";
        }

        return "";
    }

    // ===== DELETE =====
    @DeleteMapping("/delete")
    public String deleteExcel() {

        service.deleteFile();

        return "Holiday Excel Deleted";
    }
}
