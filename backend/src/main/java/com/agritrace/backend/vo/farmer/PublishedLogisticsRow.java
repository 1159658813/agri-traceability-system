package com.agritrace.backend.vo.farmer;

import java.time.LocalDateTime;

public class PublishedLogisticsRow {
    private Long id;
    private String eventType;
    private LocalDateTime eventAt;
    private String publicCity;
    private String detailPlace;
    private String logisticsNo;
    private String remark;
    private Long createdBy;
    private String recorderName;
    private LocalDateTime createdAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }
    public LocalDateTime getEventAt() { return eventAt; }
    public void setEventAt(LocalDateTime eventAt) { this.eventAt = eventAt; }
    public String getPublicCity() { return publicCity; }
    public void setPublicCity(String publicCity) { this.publicCity = publicCity; }
    public String getDetailPlace() { return detailPlace; }
    public void setDetailPlace(String detailPlace) { this.detailPlace = detailPlace; }
    public String getLogisticsNo() { return logisticsNo; }
    public void setLogisticsNo(String logisticsNo) { this.logisticsNo = logisticsNo; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
    public Long getCreatedBy() { return createdBy; }
    public void setCreatedBy(Long createdBy) { this.createdBy = createdBy; }
    public String getRecorderName() { return recorderName; }
    public void setRecorderName(String recorderName) { this.recorderName = recorderName; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
