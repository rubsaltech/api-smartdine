package com.rubsaltech.smartdine.pos.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.rubsaltech.smartdine.pos.RestaurantTable;
import org.junit.jupiter.api.Test;

class FloorPlanOverlapTest {

    private static RestaurantTable at(int x, int y, int w, int h) {
        RestaurantTable t = new RestaurantTable();
        t.setPosX(x);
        t.setPosY(y);
        t.setWidth(w);
        t.setHeight(h);
        return t;
    }

    @Test
    void touchingEdgesDoNotOverlap() {
        assertThat(FloorPlanService.overlaps(at(0, 0, 2, 2), at(2, 0, 2, 2))).isFalse();
        assertThat(FloorPlanService.overlaps(at(0, 0, 2, 2), at(0, 2, 2, 2))).isFalse();
    }

    @Test
    void sharedCellOverlaps() {
        assertThat(FloorPlanService.overlaps(at(0, 0, 2, 2), at(1, 1, 2, 2))).isTrue();
        assertThat(FloorPlanService.overlaps(at(0, 0, 4, 1), at(2, 0, 1, 3))).isTrue();
    }

    @Test
    void containedTableOverlaps() {
        assertThat(FloorPlanService.overlaps(at(0, 0, 6, 6), at(2, 2, 1, 1))).isTrue();
    }
}
