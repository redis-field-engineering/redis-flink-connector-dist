package com.redis;

public class DemoOrder {
    private String id;
    private String customerId;
    private long createdAt;
    private int quantity;
    private String status;

    public DemoOrder() {
    }

    public DemoOrder(String id, String customerId, long createdAt, int quantity, String status) {
        this.id = id;
        this.customerId = customerId;
        this.createdAt = createdAt;
        this.quantity = quantity;
        this.status = status;
    }

    public String getId() {
        return id;
    }

    public String getCustomerId() {
        return customerId;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public int getQuantity() {
        return quantity;
    }

    public String getStatus() {
        return status;
    }
}
