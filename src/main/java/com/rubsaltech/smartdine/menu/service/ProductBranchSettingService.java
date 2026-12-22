package com.rubsaltech.smartdine.menu.service;

import com.rubsaltech.smartdine.common.exception.NotFoundException;
import com.rubsaltech.smartdine.menu.Product;
import com.rubsaltech.smartdine.menu.ProductBranchSetting;
import com.rubsaltech.smartdine.menu.dto.ProductBranchSettingRequest;
import com.rubsaltech.smartdine.menu.repository.ProductBranchSettingRepository;
import com.rubsaltech.smartdine.menu.repository.ProductRepository;
import com.rubsaltech.smartdine.platform.Branch;
import com.rubsaltech.smartdine.platform.repository.BranchRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * BO-05: branch/channel prices, taxes and sold-out status. These apply
 * immediately to the live catalog - no new menu version needed - while
 * existing orders keep the snapshot they were placed with.
 */
@Service
public class ProductBranchSettingService {

    private final ProductBranchSettingRepository repository;
    private final ProductRepository productRepository;
    private final BranchRepository branchRepository;

    public ProductBranchSettingService(ProductBranchSettingRepository repository, ProductRepository productRepository,
                                        BranchRepository branchRepository) {
        this.repository = repository;
        this.productRepository = productRepository;
        this.branchRepository = branchRepository;
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional
    public ProductBranchSetting upsert(ProductBranchSettingRequest request) {
        Product product = productRepository.findById(request.productId())
                .orElseThrow(() -> new NotFoundException("Product not found"));
        Branch branch = branchRepository.findById(request.branchId())
                .orElseThrow(() -> new NotFoundException("Branch not found"));

        ProductBranchSetting setting = repository.findByBranchIdAndProductId(request.branchId(), request.productId())
                .orElseGet(ProductBranchSetting::new);
        setting.setBranch(branch);
        setting.setProduct(product);
        setting.setPriceMinor(request.priceMinor());
        setting.setTaxRateBps(request.taxRateBps());
        setting.setTillEnabled(request.tillEnabled());
        setting.setKioskEnabled(request.kioskEnabled());
        setting.setOnlineEnabled(request.onlineEnabled());
        setting.setSoldOut(request.soldOut());
        return repository.save(setting);
    }
}
