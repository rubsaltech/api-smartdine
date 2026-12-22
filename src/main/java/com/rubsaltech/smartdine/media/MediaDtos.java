package com.rubsaltech.smartdine.media;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class MediaDtos {

    private MediaDtos() {
    }

    public record MediaView(UUID id, String fileName, String contentType, int sizeBytes, Instant createdAt) {
        public String url() {
            return MediaAsset.PUBLIC_PATH + id;
        }
    }

    /** One library entry as the back office shows it: where it is used decides whether it can be deleted. */
    public record MediaResponse(UUID id, String url, String fileName, String contentType, int sizeBytes,
                                Instant createdAt, List<String> usedBy) {
        public static MediaResponse of(MediaView v, List<String> usedBy) {
            return new MediaResponse(v.id(), v.url(), v.fileName(), v.contentType(), v.sizeBytes(), v.createdAt(), usedBy);
        }
    }

    public record MediaLibrary(List<MediaResponse> items, long totalBytes, int maxFileBytes) {}
}
