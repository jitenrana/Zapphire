package com.zaphire2.applicationservice.service.impl;

import com.zaphire2.applicationservice.service.FileStorageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import java.time.Duration;
import java.io.IOException;
import java.util.UUID;

@Slf4j
@Service
public class FileStorageServiceImpl implements FileStorageService {

    private final S3Client s3Client;

    @Value("${aws.access-key}")
    private String accessKey;

    @Value("${aws.secret-key}")
    private String secretKey;

    @Value("${aws.s3.bucket}")
    private String bucketName;

    @Value("${aws.s3.region}")
    private String region;

    public FileStorageServiceImpl(S3Client s3Client) {
        this.s3Client = s3Client;
    }

    @Override
    public String uploadResume(MultipartFile file,
                               String applicantEmail) throws IOException {
        // Validate file type
        String contentType = file.getContentType();
        if (contentType == null ||
                (!contentType.equals("application/pdf") &&
                        !contentType.equals("application/msword") &&
                        !contentType.contains("wordprocessingml"))) {
            throw new IllegalArgumentException(
                    "Only PDF and Word documents are allowed");
        }

        // Validate file size — max 5MB
        if (file.getSize() > 5 * 1024 * 1024) {
            throw new IllegalArgumentException(
                    "File size cannot exceed 5MB");
        }

        // Generate unique file name
        String extension = getExtension(file.getOriginalFilename());
        String fileName = "resumes/" + applicantEmail + "/"
                + UUID.randomUUID() + "." + extension;

        log.info("Uploading resume to S3: {}", fileName);

        PutObjectRequest putRequest = PutObjectRequest.builder()
                .bucket(bucketName)
                .key(fileName)
                .contentType(contentType)
                .build();

        s3Client.putObject(putRequest,
                RequestBody.fromBytes(file.getBytes()));

        String fileUrl = "https://" + bucketName + ".s3." + region
                + ".amazonaws.com/" + fileName;

        log.info("Resume uploaded successfully: {}", fileUrl);
        return fileUrl;
    }

    private String getExtension(String filename) {
        if (filename == null) return "pdf";
        int lastDot = filename.lastIndexOf('.');
        return lastDot > 0 ? filename.substring(lastDot + 1) : "pdf";
    }

    @Override
    public String generatePresignedUrl(String resumeUrl) {
        try {
            // Extract S3 key from URL
            int idx = resumeUrl.indexOf("amazonaws.com/");
            if (idx == -1) {
                throw new RuntimeException("Invalid S3 URL");
            }
            String s3Key = resumeUrl.substring(
                    idx + "amazonaws.com/".length());

            log.info("Generating pre-signed URL for key: {}", s3Key);

            // Build pre-signer
            S3Presigner presigner = S3Presigner.builder()
                    .region(Region.of(region))
                    .credentialsProvider(
                            StaticCredentialsProvider.create(
                                    AwsBasicCredentials.create(
                                            accessKey, secretKey)))
                    .build();

            // Create pre-signed request valid for 1 hour
            GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                    .bucket(bucketName)
                    .key(s3Key)
                    .build();

            GetObjectPresignRequest presignRequest =
                    GetObjectPresignRequest.builder()
                            .signatureDuration(Duration.ofHours(1))
                            .getObjectRequest(getObjectRequest)
                            .build();

            PresignedGetObjectRequest presignedRequest =
                    presigner.presignGetObject(presignRequest);

            String presignedUrl = presignedRequest.url().toString();
            presigner.close();

            log.info("Pre-signed URL generated successfully");
            return presignedUrl;

        } catch (Exception e) {
            log.error("Failed to generate pre-signed URL: {}",
                    e.getMessage());
            throw new RuntimeException(
                    "Failed to generate resume access URL");
        }
    }
}
