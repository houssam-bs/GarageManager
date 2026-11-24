package com.garagemanager.model;

import java.time.LocalDateTime;

public class Notification {
    private long id;
    private int repairId;
    private String authorName, message;
    private NotificationType type;
    private LocalDateTime createdAt;
    private boolean read;

    public long getId() { return id; }
    public void setId(long v) { id = v; }
    public int getRepairId() { return repairId; }
    public void setRepairId(int v) { repairId = v; }
    public String getAuthorName() { return authorName; }
    public void setAuthorName(String v) { authorName = v; }
    public String getMessage() { return message; }
    public void setMessage(String v) { message = v; }
    public NotificationType getType() { return type; }
    public void setType(NotificationType v) { type = v; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime v) { createdAt = v; }
    public boolean isRead() { return read; }
    public void setRead(boolean v) { read = v; }
}
