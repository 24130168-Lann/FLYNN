package com.example.doanltdd_flynn.modell;

import com.google.firebase.firestore.Exclude;

public class PlantHistory {

    private String historyId;
    private String userId;
    private String plantName;
    private String imageUrl;
    private int companionDays;
    private int longestStreak;
    private String deletedAt;

    
    public PlantHistory() {
    }

    
    public PlantHistory(String historyId, String userId,
                        String plantName, String imageUrl,
                        int companionDays, int longestStreak,
                        String deletedAt) {

        this.historyId = historyId;
        this.userId = userId;
        this.plantName = plantName;
        this.imageUrl = imageUrl;
        this.companionDays = companionDays;
        this.longestStreak = longestStreak;
        this.deletedAt = deletedAt;
    }

    public String getHistoryId() {
        return historyId;
    }

    public void setHistoryId(String historyId) {
        this.historyId = historyId;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getPlantName() {
        return plantName;
    }

    public void setPlantName(String plantName) {
        this.plantName = plantName;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public int getCompanionDays() {
        return companionDays;
    }

    public void setCompanionDays(int companionDays) {
        this.companionDays = companionDays;
    }

    public int getLongestStreak() {
        return longestStreak;
    }

    public void setLongestStreak(int longestStreak) {
        this.longestStreak = longestStreak;
    }

    public String getDeletedAt() {
        return deletedAt;
    }

    public void setDeletedAt(String deletedAt) {
        this.deletedAt = deletedAt;
    }

   
    @Exclude
    public String getMemoryMessage() {
        return "Bạn đã ở bên " + plantName
                + " được " + companionDays + " ngày";
    }
}
