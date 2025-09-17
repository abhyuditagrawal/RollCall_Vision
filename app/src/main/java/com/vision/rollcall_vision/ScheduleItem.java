package com.vision.rollcall_vision;

public class ScheduleItem {
    private String day;
    private String time;
    private String subject;
    private String room;
    private String teacher; // New field

    public ScheduleItem(String day, String time, String subject, String room) {
        this.day = day;
        this.time = time;
        this.subject = subject;
        this.room = room;
        this.teacher = "";
    }

    public ScheduleItem(String day, String time, String subject, String room, String teacher) {
        this.day = day;
        this.time = time;
        this.subject = subject;
        this.room = room;
        this.teacher = teacher;
    }

    // Getters
    public String getDay() { return day; }
    public String getTime() { return time; }
    public String getSubject() { return subject; }
    public String getRoom() { return room; }
    public String getTeacher() { return teacher; }

    // Setters
    public void setDay(String day) { this.day = day; }
    public void setTime(String time) { this.time = time; }
    public void setSubject(String subject) { this.subject = subject; }
    public void setRoom(String room) { this.room = room; }
    public void setTeacher(String teacher) { this.teacher = teacher; }

    @Override
    public String toString() {
        return "ScheduleItem{" +
                "day='" + day + '\'' +
                ", time='" + time + '\'' +
                ", subject='" + subject + '\'' +
                ", room='" + room + '\'' +
                ", teacher='" + teacher + '\'' +
                '}';
    }
}
