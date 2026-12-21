package com.campuslostfound.controller;

import com.campuslostfound.common.ApiResponse;
import com.campuslostfound.dto.UploadResponse;
import com.campuslostfound.service.FileStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
public class FileController {

    private final FileStorageService fileStorageService;

    @PostMapping("/images")
    public ApiResponse<UploadResponse> uploadImage(@RequestParam("file") MultipartFile file) {
        return ApiResponse.success("图片上传成功", fileStorageService.storeImage(file));
    }
}
