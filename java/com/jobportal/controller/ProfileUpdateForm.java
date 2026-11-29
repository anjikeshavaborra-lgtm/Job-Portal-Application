package com.jobportal.controller;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ProfileUpdateForm {

    @NotBlank
    @Size(max = 100)
    private String fullName;

    @Size(max = 500)
    private String skills;

    private String preferredWorkLocation;
    
    private Double maxCommuteDistance;

    private boolean smsNotificationsEnabled = true;

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getSkills() {
        return skills;
    }

    public void setSkills(String skills) {
        this.skills = skills;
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

    public boolean isSmsNotificationsEnabled() {
        return smsNotificationsEnabled;
    }

    public void setSmsNotificationsEnabled(boolean smsNotificationsEnabled) {
        this.smsNotificationsEnabled = smsNotificationsEnabled;
    }
}
