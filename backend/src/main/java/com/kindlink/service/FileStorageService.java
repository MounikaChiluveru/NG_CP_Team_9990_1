package com.kindlink.service;

import com.kindlink.exception.BadRequestException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

@Service
public class FileStorageService {

    private static final long MAX_IMAGE_BYTES = 5L * 1024 * 1024;
    private static final long MAX_VIDEO_BYTES = 25L * 1024 * 1024;
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("png", "jpg", "jpeg", "webp");
    private static final Set<String> ALLOWED_MIME_TYPES = Set.of(
            "image/png", "image/jpeg", "image/jpg", "image/webp"
    );
    private static final Set<String> ALLOWED_VIDEO_EXTENSIONS = Set.of("mp4", "webm", "mov");
    private static final Set<String> ALLOWED_VIDEO_MIMES = Set.of(
            "video/mp4", "video/webm", "video/quicktime"
    );

    private final Path uploadRoot;

    public FileStorageService(@Value("${kindlink.upload.dir:uploads}") String uploadDir) {
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.uploadRoot);
        } catch (IOException ex) {
            throw new RuntimeException("Could not initialize upload directory", ex);
        }
    }

    public String storeImage(MultipartFile file, String subFolder) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Please select an image file to upload.");
        }
        if (file.getSize() > MAX_IMAGE_BYTES) {
            throw new BadRequestException("Image file size cannot exceed 5 MB.");
        }

        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_MIME_TYPES.contains(contentType.toLowerCase())) {
            throw new BadRequestException("Only PNG, JPG, JPEG, and WEBP image files are allowed.");
        }

        String originalName = file.getOriginalFilename();
        String ext = "";
        if (originalName != null && originalName.contains(".")) {
            ext = originalName.substring(originalName.lastIndexOf('.') + 1).toLowerCase();
        }
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new BadRequestException("Invalid image file extension.");
        }

        try {
            Path targetDir = uploadRoot.resolve(subFolder).normalize();
            Files.createDirectories(targetDir);
            String filename = UUID.randomUUID() + "." + ext;
            Path targetFile = targetDir.resolve(filename);
            Files.copy(file.getInputStream(), targetFile, StandardCopyOption.REPLACE_EXISTING);
            return "/uploads/" + subFolder + "/" + filename;
        } catch (IOException ex) {
            throw new RuntimeException("Failed to store uploaded image.", ex);
        }
    }

    private static final Set<String> ALLOWED_DOC_EXTENSIONS = Set.of("png", "jpg", "jpeg", "webp", "pdf");
    private static final Set<String> ALLOWED_DOC_MIMES = Set.of(
            "image/png", "image/jpeg", "image/jpg", "image/webp", "application/pdf"
    );

    public String storeDocumentOrImage(MultipartFile file, String subFolder) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Please select a file to upload.");
        }
        if (file.getSize() > MAX_IMAGE_BYTES) {
            throw new BadRequestException("Certificate file size cannot exceed 5 MB.");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_DOC_MIMES.contains(contentType.toLowerCase())) {
            throw new BadRequestException("Only PNG, JPG, JPEG, WEBP, or PDF files are allowed for certificates.");
        }
        String originalName = file.getOriginalFilename();
        String ext = "";
        if (originalName != null && originalName.contains(".")) {
            ext = originalName.substring(originalName.lastIndexOf('.') + 1).toLowerCase();
        }
        if (!ALLOWED_DOC_EXTENSIONS.contains(ext)) {
            throw new BadRequestException("Invalid file extension. Use PNG, JPG, WEBP, or PDF.");
        }
        try {
            Path targetDir = uploadRoot.resolve(subFolder).normalize();
            Files.createDirectories(targetDir);
            String filename = UUID.randomUUID() + "." + ext;
            Path targetFile = targetDir.resolve(filename);
            Files.copy(file.getInputStream(), targetFile, StandardCopyOption.REPLACE_EXISTING);
            return "/uploads/" + subFolder + "/" + filename;
        } catch (IOException ex) {
            throw new RuntimeException("Failed to store uploaded file.", ex);
        }
    }

    public String storeVideo(MultipartFile file, String subFolder) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Please select a video file to upload.");
        }
        if (file.getSize() > MAX_VIDEO_BYTES) {
            throw new BadRequestException("Video file exceeds the 25 MB limit. Please upload a shorter or compressed MP4/WebM clip.");
        }

        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_VIDEO_MIMES.contains(contentType.toLowerCase())) {
            throw new BadRequestException("Unsupported video format. Only MP4, WebM, and MOV demonstration videos are supported.");
        }

        String originalName = file.getOriginalFilename();
        String ext = "";
        if (originalName != null && originalName.contains(".")) {
            ext = originalName.substring(originalName.lastIndexOf('.') + 1).toLowerCase();
        }
        if (!ALLOWED_VIDEO_EXTENSIONS.contains(ext)) {
            throw new BadRequestException("Invalid video file extension. Use .mp4, .webm, or .mov.");
        }

        try {
            Path targetDir = uploadRoot.resolve(subFolder).normalize();
            Files.createDirectories(targetDir);
            String filename = UUID.randomUUID() + "." + ext;
            Path targetFile = targetDir.resolve(filename);
            Files.copy(file.getInputStream(), targetFile, StandardCopyOption.REPLACE_EXISTING);
            return "/uploads/" + subFolder + "/" + filename;
        } catch (IOException ex) {
            throw new RuntimeException("Failed to store uploaded video.", ex);
        }
    }

    public void deleteLocalUpload(String publicUrl) {
        if (publicUrl == null || !publicUrl.startsWith("/uploads/")) {
            return;
        }
        try {
            String relative = publicUrl.substring("/uploads/".length());
            Path filePath = uploadRoot.resolve(relative).normalize();
            if (filePath.startsWith(uploadRoot)) {
                Files.deleteIfExists(filePath);
            }
        } catch (IOException ignored) {
        }
    }
}
