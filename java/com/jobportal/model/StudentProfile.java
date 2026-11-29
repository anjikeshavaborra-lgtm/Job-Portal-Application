package com.jobportal.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "student_profiles")
public class StudentProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;

    @Column(length = 500)
    @Size(max = 500)
    private String skills;

    private String resumeFileName;
    private String resumeStorePath;
    private String resumeMimeType;

    // Location fields for Innovation Module
    @Column
    private Double locationLatitude;

    @Column
    private Double locationLongitude;

    @Column
    private String preferredWorkLocation;

    @Column
    private Double maxCommuteDistance; // in kilometers

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public AppUser getUser() {
        return user;
    }

    public void setUser(AppUser user) {
        this.user = user;
    }

    public String getSkills() {
        return skills;
    }

    public void setSkills(String skills) {
        this.skills = skills;
    }

    public String getResumeFileName() {
        return resumeFileName;
    }

    public void setResumeFileName(String resumeFileName) {
        this.resumeFileName = resumeFileName;
    }

    public String getResumeStorePath() {
        return resumeStorePath;
    }

    public void setResumeStorePath(String resumeStorePath) {
        this.resumeStorePath = resumeStorePath;
    }

    public String getResumeMimeType() {
        return resumeMimeType;
    }

    public void setResumeMimeType(String resumeMimeType) {
        this.resumeMimeType = resumeMimeType;
    }

    public Double getLocationLatitude() {
        return locationLatitude;
    }

    public void setLocationLatitude(Double locationLatitude) {
        this.locationLatitude = locationLatitude;
    }

    public Double getLocationLongitude() {
        return locationLongitude;
    }

    public void setLocationLongitude(Double locationLongitude) {
        this.locationLongitude = locationLongitude;
    }

    public String getPreferredWorkLocation() {
        return preferredWorkLocation;
    }

    public void setPreferredWorkLocation(String preferredWorkLocation) {
        this.preferredWorkLocation = preferredWorkLocation;
    }

    public Double getMaxCommuteDistance() {
        return maxCommuteDistance;
    }

    public void setMaxCommuteDistance(Double maxCommuteDistance) {
        this.maxCommuteDistance = maxCommuteDistance;
    }
}
