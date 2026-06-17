package com.example.roster.controller;

import com.example.roster.model.ImageData;
import com.example.roster.repository.ImageDataRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

@RestController
@RequestMapping("/images")
@CrossOrigin(origins = "*")
public class ImageController {

    private static final String UPLOAD_DIR = "uploads/";

    @Autowired
    private ImageDataRepository repository;

    @PostMapping("/upload")
    public ResponseEntity<?> uploadImage(@RequestParam("file") MultipartFile file) {

        try {

            File dir = new File(UPLOAD_DIR);

            if (!dir.exists()) {
                dir.mkdirs();
            }

            String fileName = System.currentTimeMillis() + "_" + file.getOriginalFilename();

            String filePath = UPLOAD_DIR + fileName;

            Files.write(Paths.get(filePath), file.getBytes());

            // delete old image if exists
            List<ImageData> oldImages = repository.findAll();

            for (ImageData img : oldImages) {

                File oldFile = new File(img.getImagePath());

                if (oldFile.exists()) {
                    oldFile.delete();
                }

                repository.delete(img);
            }

            ImageData image = new ImageData();

            image.setImageName(fileName);
            image.setImagePath(filePath);

            repository.save(image);

            return ResponseEntity.ok(image);

        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                .body("Upload failed");
        }
    }

    @GetMapping
    public ResponseEntity<?> getImage() {

        List<ImageData> images = repository.findAll();

        if (images.isEmpty()) {


            return ResponseEntity.ok().body("{}");
        }

        return ResponseEntity.ok(images.get(0));
    }

    @DeleteMapping
    public ResponseEntity<?> deleteImage() {

        try {

            List<ImageData> images = repository.findAll();

            for (ImageData img : images) {

                File file = new File(img.getImagePath());

                if (file.exists()) {
                    file.delete();
                }

                repository.delete(img);
            }

            return ResponseEntity.ok("Deleted");

        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                .body("Delete failed");
        }
    }
}
