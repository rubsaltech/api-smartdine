package com.rubsaltech.smartdine.media;

import com.rubsaltech.smartdine.common.exception.BadRequestException;
import com.rubsaltech.smartdine.common.exception.ConflictException;
import com.rubsaltech.smartdine.common.exception.NotFoundException;
import com.rubsaltech.smartdine.media.MediaDtos.MediaLibrary;
import com.rubsaltech.smartdine.media.MediaDtos.MediaResponse;
import com.rubsaltech.smartdine.media.MediaDtos.MediaView;
import com.rubsaltech.smartdine.platform.repository.AppUserRepository;
import com.rubsaltech.smartdine.security.CurrentUser;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/** Image storage for the back office: upload (max 5 MB, real JPEG/PNG/WebP/GIF only), list, delete. */
@Service
public class MediaService {

    private final MediaAssetRepository repository;
    private final AppUserRepository appUserRepository;

    public MediaService(MediaAssetRepository repository, AppUserRepository appUserRepository) {
        this.repository = repository;
        this.appUserRepository = appUserRepository;
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional
    public MediaResponse upload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Choose an image to upload");
        }
        if (file.getSize() > MediaAsset.MAX_BYTES) {
            throw new BadRequestException("Image is larger than 5 MB - please use a smaller picture");
        }
        byte[] data;
        try {
            data = file.getBytes();
        } catch (IOException e) {
            throw new BadRequestException("The image could not be read");
        }
        String contentType = detectImageType(data);
        if (contentType == null) {
            throw new BadRequestException("Only JPG, PNG, WebP or GIF images can be uploaded");
        }
        String sha256 = sha256(data);
        // the same picture uploaded twice is stored once
        var existing = repository.findViewBySha256(sha256);
        if (existing.isPresent()) {
            return MediaResponse.of(existing.get(), usedBy(existing.get().url()));
        }

        MediaAsset asset = new MediaAsset();
        asset.setFileName(cleanFileName(file.getOriginalFilename()));
        asset.setContentType(contentType);
        asset.setSizeBytes(data.length);
        asset.setSha256(sha256);
        asset.setData(data);
        asset.setCreatedBy(appUserRepository.getReferenceById(CurrentUser.get().userId()));
        asset = repository.save(asset);
        return MediaResponse.of(new MediaView(asset.getId(), asset.getFileName(), contentType, data.length,
                asset.getCreatedAt()), List.of());
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional(readOnly = true)
    public MediaLibrary library() {
        List<MediaResponse> items = repository.listViews().stream()
                .map(v -> MediaResponse.of(v, usedBy(v.url()))).toList();
        return new MediaLibrary(items, repository.totalBytes(), MediaAsset.MAX_BYTES);
    }

    /** Refused while a menu item or branch still shows the image, so nothing ends up with a broken picture. */
    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional
    public void delete(UUID id) {
        MediaAsset asset = repository.findById(id).orElseThrow(() -> new NotFoundException("Image not found"));
        List<String> used = usedBy(asset.publicUrl());
        if (!used.isEmpty()) {
            throw new ConflictException("This image is still used by " + String.join(", ", used)
                    + " - change their picture first");
        }
        repository.delete(asset);
    }

    /** Public read for <img> tags on the website, kiosk and POS; ids are random UUIDs. */
    @Transactional(readOnly = true)
    public MediaAsset getPublic(UUID id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException("Image not found"));
    }

    private List<String> usedBy(String url) {
        List<String> out = new ArrayList<>();
        repository.productsUsing(url).stream().distinct().forEach(n -> out.add("menu item \"" + n + "\""));
        repository.branchesUsing(url).forEach(n -> out.add("branch \"" + n + "\""));
        return out;
    }

    /** Trusts the file's bytes, not its name or the browser's content type. SVG is deliberately not allowed. */
    static String detectImageType(byte[] d) {
        if (d.length >= 3 && (d[0] & 0xFF) == 0xFF && (d[1] & 0xFF) == 0xD8 && (d[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        if (d.length >= 8 && (d[0] & 0xFF) == 0x89 && d[1] == 'P' && d[2] == 'N' && d[3] == 'G'
                && d[4] == 0x0D && d[5] == 0x0A && d[6] == 0x1A && d[7] == 0x0A) {
            return "image/png";
        }
        if (d.length >= 6 && d[0] == 'G' && d[1] == 'I' && d[2] == 'F' && d[3] == '8'
                && (d[4] == '7' || d[4] == '9') && d[5] == 'a') {
            return "image/gif";
        }
        if (d.length >= 12 && d[0] == 'R' && d[1] == 'I' && d[2] == 'F' && d[3] == 'F'
                && d[8] == 'W' && d[9] == 'E' && d[10] == 'B' && d[11] == 'P') {
            return "image/webp";
        }
        return null;
    }

    static String cleanFileName(String original) {
        if (original == null || original.isBlank()) {
            return "image";
        }
        String name = original.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1).replaceAll("[\\p{Cntrl}\"]", "").trim();
        if (name.isEmpty()) {
            return "image";
        }
        return name.length() > 200 ? name.substring(name.length() - 200) : name;
    }

    private static String sha256(byte[] data) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
