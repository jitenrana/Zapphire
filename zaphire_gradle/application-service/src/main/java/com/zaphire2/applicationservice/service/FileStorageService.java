package com.zaphire2.applicationservice.service;

import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;

public interface FileStorageService {
    String uploadResume(MultipartFile file, String applicantEmail) throws IOException;
    String generatePresignedUrl(String resumeUrl);
}