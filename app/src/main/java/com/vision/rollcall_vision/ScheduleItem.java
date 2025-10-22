package com.vision.rollcall_vision;

public class ScheduleItem {

    private int id;
    private String day;
    private String time;
    private String subject;
    private String room;
    private String teacher;

    // Default constructor
    public ScheduleItem() {
        this.id = 0;
        this.day = "";
        this.time = "";
        this.subject = "";
        this.room = "";
        this.teacher = "";
    }

    // Constructor without id
    public ScheduleItem(String day, String time, String subject, String room) {
        this.day = day;
        this.time = time;
        this.subject = subject;
        this.room = room;
        this.teacher = "";
    }

    // Constructor with teacher
    public ScheduleItem(String day, String time, String subject, String room, String teacher) {
        this.day = day;
        this.time = time;
        this.subject = subject;
        this.room = room;
        this.teacher = teacher;
    }

    // ========== GETTERS ========== //

    public int getId() { return id; }
    public String getDay() { return day; }
    public String getTime() { return time; }
    public String getSubject() { return subject; }
    public String getRoom() { return room; }
    public String getTeacher() { return teacher; }

    // ✨ NEW: Alias getters for compatibility
    public String getCourse() { return subject; }
    public String getInstructor() { return teacher; }

    // ========== SETTERS ========== //

    public void setId(int id) { this.id = id; }
    public void setDay(String day) { this.day = day; }
    public void setTime(String time) { this.time = time; }
    public void setSubject(String subject) { this.subject = subject; }
    public void setRoom(String room) { this.room = room; }
    public void setTeacher(String teacher) { this.teacher = teacher; }

    // ✨ NEW: Alias setters for compatibility
    public void setCourse(String course) { this.subject = course; }
    public void setInstructor(String instructor) { this.teacher = instructor; }

    @Override
    public String toString() {
        return "ScheduleItem{" +
                "id=" + id +
                ", day='" + day + '\'' +
                ", time='" + time + '\'' +
                ", subject='" + subject + '\'' +
                ", room='" + room + '\'' +
                ", teacher='" + teacher + '\'' +
                '}';
    }
}
