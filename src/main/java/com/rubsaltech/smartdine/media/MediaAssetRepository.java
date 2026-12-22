package com.rubsaltech.smartdine.media;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MediaAssetRepository extends JpaRepository<MediaAsset, UUID> {

    /** Metadata only: the library list must not drag every image's bytes out of the database. */
    @Query("select new com.rubsaltech.smartdine.media.MediaDtos$MediaView(m.id, m.fileName, m.contentType, m.sizeBytes, m.createdAt)"
            + " from MediaAsset m order by m.createdAt desc")
    List<MediaDtos.MediaView> listViews();

    @Query("select coalesce(sum(m.sizeBytes), 0) from MediaAsset m")
    long totalBytes();

    @Query("select new com.rubsaltech.smartdine.media.MediaDtos$MediaView(m.id, m.fileName, m.contentType, m.sizeBytes, m.createdAt)"
            + " from MediaAsset m where m.sha256 = :sha256")
    Optional<MediaDtos.MediaView> findViewBySha256(@Param("sha256") String sha256);

    /** Menu items (draft or live menu) and branches currently showing this image. */
    @Query("select p.name from Product p where p.imageUrl = :url"
            + " and p.menuVersion.status in (com.rubsaltech.smartdine.menu.MenuVersionStatus.DRAFT,"
            + " com.rubsaltech.smartdine.menu.MenuVersionStatus.PUBLISHED)")
    List<String> productsUsing(@Param("url") String url);

    @Query("select b.name from Branch b where b.imageUrl = :url")
    List<String> branchesUsing(@Param("url") String url);
}
