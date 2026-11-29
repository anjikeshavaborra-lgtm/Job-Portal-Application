package com.jobportal.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Entity representing geocoded location information for a job.
 */
@Entity
@Table(name = "job_locations")
public class JobLocation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "job_id", nullable = false, unique = true)
    private Job job;

    @Column(nullable = false)
    private String address;

    @Column
    private Double latitude;

    @Column
    private Double longitude;

    @Column
    private LocalDateTime geocodedAt;

    @Column
    private boolean geocodingFailed = false;

    public JobLocation() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Job getJob() {
        return job;
    }

    public void setJob(Job job) {
        this.job = job;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public Double getLatitude() {
        return latitude;
    }

    public void setLatitude(Double latitude) {
        this.latitude = latitude;
    }

    public Double getLongitude() {
        return longitude;
    }

    public void setLongitude(Double longitude) {
        this.longitude = longitude;
    }

    public LocalDateTime getGeocodedAt() {
        return geocodedAt;
    }

    public void setGeocodedAt(LocalDateTime geocodedAt) {
        this.geocodedAt = geocodedAt;
    }

    public boolean isGeocodingFailed() {
        return geocodingFailed;
    }

    public void setGeocodingFailed(boolean geocodingFailed) {
        this.geocodingFailed = geocodingFailed;
    }
}
