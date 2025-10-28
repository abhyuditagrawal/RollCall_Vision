package com.vision.rollcall_vision;

public class Timetable {
    private int id;
    private String userId;
    private String imagePath;
    private String scheduleJson;

    public Timetable() {
    }

    public Timetable(int id, String userId, String imagePath, String scheduleJson) {
        this.id = id;
        this.userId = userId;
        this.imagePath = imagePath;
        this.scheduleJson = scheduleJson;
    }

    public int getId() { return id; }
    public String getUserId() { return userId; }
    public String getImagePath() { return imagePath; }
    public String getScheduleJson() { return scheduleJson; }

    public void setId(int id) { this.id = id; }
    public void setUserId(String userId) { this.userId = userId; }
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }
    public void setScheduleJson(String scheduleJson) { this.scheduleJson = scheduleJson; }

    @Override
    public String toString() {
        return "Timetable{" +
                "id=" + id +
                ", userId='" + userId + '\'' +
                ", imagePath='" + imagePath + '\'' +
                ", scheduleJson='" + scheduleJson + '\'' +
                '}';
    }
}
