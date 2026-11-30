package com.example.doanltdd_flynn.modell;


public class StreakSummary {
    private final int highestCurrentStreak;
    private final int holdingCount;
    private final int totalPlants;
    private final int maxStreakRecord;

    public StreakSummary(int highestCurrentStreak, int holdingCount,
                         int totalPlants, int maxStreakRecord) {
        this.highestCurrentStreak = highestCurrentStreak;
        this.holdingCount = holdingCount;
        this.totalPlants = totalPlants;
        this.maxStreakRecord = maxStreakRecord;
    }

    public int getHighestCurrentStreak() { return highestCurrentStreak; }
    public int getHoldingCount() { return holdingCount; }
    public int getTotalPlants() { return totalPlants; }
    public int getMaxStreakRecord() { return maxStreakRecord; }
}
