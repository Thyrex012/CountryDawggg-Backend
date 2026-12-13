package com.codewiththyrex.store.service;

import com.codewiththyrex.store.config.R2Properties;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Map;

@Service
public class ImageStorageService {

    // Content-Type -> file extension. Anything not listed here is rejected.
    private static final Map<String, String> ALLOWED_TYPES = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp"
    );

    private final S3Client s3Client;
    private final R2Properties props;

    public ImageStorageService(S3Client s3Client, R2Properties props) {
        this.s3Client = s3Client;
        this.props = props;
    }

    /** Uploads the file to R2 as products/{sku}.{ext} and returns the object key. */
    public String upload(String sku, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Image file is required");
        }

        String extension = ALLOWED_TYPES.get(file.getContentType());
        if (extension == null) {
            throw new IllegalArgumentException(
                    "Unsupported image type: " + file.getContentType() + ". Allowed: JPEG, PNG, WebP");
        }

        String key = "products/" + sku + "." + extension;

        PutObjectRequest request = PutObjectRequest.builder()
                .bucket(props.bucket())
                .key(key)
                .contentType(file.getContentType())
                .cacheControl("public, max-age=86400")
                .build();

        try {
            s3Client.putObject(request, RequestBody.fromInputStream(file.getInputStream(), file.getSize()));
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read uploaded image", e);
        }

        return key;
    }

    public void delete(String key) {
        s3Client.deleteObject(DeleteObjectRequest.builder()
                .bucket(props.bucket())
                .key(key)
                .build());
    }

    /** Builds the public URL for a stored key. Returns null if the key is null (no image yet). */
    public String publicUrlFor(String key) {
        if (key == null) {
            return null;
        }
        String base = props.publicBaseUrl();
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + "/" + key;
    }
}
