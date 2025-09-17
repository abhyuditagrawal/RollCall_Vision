package com.vision.rollcall_vision;

public class Timetable {
    private int id;
    private int userId;
    private String imagePath;
    private String scheduleJson;

    public Timetable() {}

    public Timetable(int id, int userId, String imagePath, String scheduleJson) {
        this.id = id;
        this.userId = userId;
        this.imagePath = imagePath;
        this.scheduleJson = scheduleJson;
    }

    // Getters
    public int getId() { return id; }
    public int getUserId() { return userId; }
    public String getImagePath() { return imagePath; }
    public String getScheduleJson() { return scheduleJson; }

    // Setters
    public void setId(int id) { this.id = id; }
    public void setUserId(int userId) { this.userId = userId; }
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }
    public void setScheduleJson(String scheduleJson) { this.scheduleJson = scheduleJson; }

    @Override
    public String toString() {
        return "Timetable{" +
                "id=" + id +
                ", userId=" + userId +
                ", imagePath='" + imagePath + '\'' +
                ", scheduleJson='" + scheduleJson + '\'' +
                '}';
    }
}
