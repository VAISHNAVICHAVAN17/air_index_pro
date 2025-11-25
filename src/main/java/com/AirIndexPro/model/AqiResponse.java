package com.AirIndexPro.model;

import java.util.Map;

public class AqiResponse {
    private String cityName;
    private String dominantPollutant;
    private int aqi;
    private String lastUpdated;
    private double latitude;
    private double longitude;

    // Getters and setters for all fields
    public String getCityName() { return cityName; }
    public void setCityName(String cityName) { this.cityName = cityName; }
    public String getAqiStatus() {
        if (aqi >= 300) return "very-unhealthy";
        else if (aqi >= 200) return "unhealthy";
        else if (aqi >= 100) return "moderate";
        else return "good";
    }

    public String getDominantPollutant() { return dominantPollutant; }
    public void setDominantPollutant(String dominantPollutant) { this.dominantPollutant = dominantPollutant; }

    public int getAqi() { return aqi; }
    public void setAqi(int aqi) { this.aqi = aqi; }
    private Map<String, Double> pollutantLevels;
    public Map<String, Double> getPollutantLevels() { return pollutantLevels; }
    public void setPollutantLevels(Map<String, Double> pollutantLevels) { this.pollutantLevels = pollutantLevels; }


   
    public String getLastUpdated() { return lastUpdated; }
    public void setLastUpdated(String lastUpdated) { this.lastUpdated = lastUpdated; }

    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }

    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }
}
