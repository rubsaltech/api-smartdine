package com.rubsaltech.smartdine.platform.dto;

import com.rubsaltech.smartdine.platform.Branch;
import com.rubsaltech.smartdine.platform.BranchStatus;
import java.util.UUID;

public record BranchResponse(UUID id, String name, String timezone, String currency,
                              String address, BranchStatus status, String imageUrl) {
    public static BranchResponse from(Branch branch) {
        return new BranchResponse(branch.getId(), branch.getName(), branch.getTimezone(),
                branch.getCurrency(), branch.getAddress(), branch.getStatus(), branch.getImageUrl());
    }
}
