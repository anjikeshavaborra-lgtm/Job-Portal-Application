package com.jobportal.model;

/**
 * Result of geocoding operation.
 */
public class GeocodingResult {
    private Coordinates coordinates;
    private boolean success;
    private String errorMessage;

    public GeocodingResult() {
    }

    public GeocodingResult(Coordinates coordinates, boolean success) {
        this.coordinates = coordinates;
        this.success = success;
    }

    public GeocodingResult(Coordinates coordinates, boolean success, String errorMessage) {
        this.coordinates = coordinates;
        this.success = success;
        this.errorMessage = errorMessage;
    }

    public static GeocodingResult success(Coordinates coordinates) {
        return new GeocodingResult(coordinates, true);
    }

    public static GeocodingResult failure(String errorMessage) {
        return new GeocodingResult(null, false, errorMessage);
    }

    public Coordinates getCoordinates() {
        return coordinates;
    }

    public void setCoordinates(Coordinates coordinates) {
        this.coordinates = coordinates;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }
}
