package com.rubsaltech.smartdine.events;

/** SRS §261 event catalogue. */
public enum EventType {
    ORDER_CREATED,
    ORDER_ACCEPTED,
    ORDER_REJECTED,
    ITEMS_FIRED,
    ITEM_VOIDED,
    PAYMENT_APPROVED,
    PAYMENT_FAILED,
    ITEM_READY,
    ORDER_READY,
    DELIVERY_DISPATCHED,
    DELIVERY_COMPLETED,
    ORDER_COMPLETED,
    MENU_PUBLISHED
}
