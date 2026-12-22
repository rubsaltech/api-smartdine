package com.rubsaltech.smartdine.order.service;

/** Tax of one order line, for prices that exclude tax (added on top) or already include it. */
public final class TaxMath {

    private TaxMath() {
    }

    /**
     * Exclusive: 10.00 at 10% -> tax 1.00 (customer pays 11.00).
     * Inclusive: 11.00 at 10% -> tax 1.00 (customer pays 11.00; 10.00 of it is the net price).
     */
    public static long lineTax(long lineTotalMinor, int rateBps, boolean inclusive) {
        if (rateBps <= 0 || lineTotalMinor == 0) {
            return 0;
        }
        return inclusive
                ? Math.round(lineTotalMinor * (double) rateBps / (10000 + rateBps))
                : Math.round(lineTotalMinor * (rateBps / 10000.0));
    }
}
