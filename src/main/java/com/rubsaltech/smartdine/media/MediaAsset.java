package com.rubsaltech.smartdine.media;

import com.rubsaltech.smartdine.common.TenantScopedEntity;
import com.rubsaltech.smartdine.platform.AppUser;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** An uploaded image (max 5 MB), stored in the database and served at {@link #PUBLIC_PATH}{id}. */
@Getter
@Setter
@Entity
@Table(name = "media_asset")
public class MediaAsset extends TenantScopedEntity {

    public static final String PUBLIC_PATH = "/api/public/media/";
    public static final int MAX_BYTES = 5 * 1024 * 1024;

    @Column(name = "file_name", nullable = false)
    private String fileName;

    @Column(name = "content_type", nullable = false, length = 50)
    private String contentType;

    @Column(name = "size_bytes", nullable = false)
    private Integer sizeBytes;

    @Column(nullable = false, length = 64)
    private String sha256;

    @Column(nullable = false)
    private byte[] data;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private AppUser createdBy;

    public String publicUrl() {
        return PUBLIC_PATH + getId();
    }
}
