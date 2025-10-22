package com.vision.rollcall_vision;

import android.os.Parcel;
import android.os.Parcelable;

import java.util.ArrayList;
import java.util.List;

public class AttendanceSession implements Parcelable {
    private String sessionId;
    private String userId;
    private String userName;
    private long timestamp;
    private int totalStudents;
    private int detectedCount;
    private boolean isMatch;
    private String imageBase64;
    private List<Student> studentList;

    // NEW FIELDS for lecture info
    private String lectureCourse;
    private String lectureTime;
    private String lectureRoom;
    private String lectureInstructor;

    public AttendanceSession() {
        // Required for Firebase
    }

    public AttendanceSession(String userId, String userName, long timestamp,
                             int totalStudents, int detectedCount, boolean isMatch,
                             String imageBase64, List<Student> studentList) {
        this.userId = userId;
        this.userName = userName;
        this.timestamp = timestamp;
        this.totalStudents = totalStudents;
        this.detectedCount = detectedCount;
        this.isMatch = isMatch;
        this.imageBase64 = imageBase64;
        this.studentList = studentList;
    }

    // Getters and Setters
    public String getSessionId() { return sessionId; }
    public void setSessionId(String sessionId) { this.sessionId = sessionId; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

    public int getTotalStudents() { return totalStudents; }
    public void setTotalStudents(int totalStudents) { this.totalStudents = totalStudents; }

    public int getDetectedCount() { return detectedCount; }
    public void setDetectedCount(int detectedCount) { this.detectedCount = detectedCount; }

    public boolean isMatch() { return isMatch; }
    public void setMatch(boolean match) { isMatch = match; }

    public String getImageBase64() { return imageBase64; }
    public void setImageBase64(String imageBase64) { this.imageBase64 = imageBase64; }

    public List<Student> getStudentList() { return studentList; }
    public void setStudentList(List<Student> studentList) { this.studentList = studentList; }

    // NEW GETTERS AND SETTERS
    public String getLectureCourse() { return lectureCourse; }
    public void setLectureCourse(String lectureCourse) { this.lectureCourse = lectureCourse; }

    public String getLectureTime() { return lectureTime; }
    public void setLectureTime(String lectureTime) { this.lectureTime = lectureTime; }

    public String getLectureRoom() { return lectureRoom; }
    public void setLectureRoom(String lectureRoom) { this.lectureRoom = lectureRoom; }

    public String getLectureInstructor() { return lectureInstructor; }
    public void setLectureInstructor(String lectureInstructor) { this.lectureInstructor = lectureInstructor; }

    // Parcelable implementation
    protected AttendanceSession(Parcel in) {
        sessionId = in.readString();
        userId = in.readString();
        userName = in.readString();
        timestamp = in.readLong();
        totalStudents = in.readInt();
        detectedCount = in.readInt();
        isMatch = in.readByte() != 0;
        imageBase64 = in.readString();
        studentList = in.createTypedArrayList(Student.CREATOR);
        lectureCourse = in.readString();
        lectureTime = in.readString();
        lectureRoom = in.readString();
        lectureInstructor = in.readString();
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(sessionId);
        dest.writeString(userId);
        dest.writeString(userName);
        dest.writeLong(timestamp);
        dest.writeInt(totalStudents);
        dest.writeInt(detectedCount);
        dest.writeByte((byte) (isMatch ? 1 : 0));
        dest.writeString(imageBase64);
        dest.writeTypedList(studentList);
        dest.writeString(lectureCourse);
        dest.writeString(lectureTime);
        dest.writeString(lectureRoom);
        dest.writeString(lectureInstructor);
    }

    @Override
    public int describeContents() {
        return 0;
    }

    public static final Creator<AttendanceSession> CREATOR = new Creator<AttendanceSession>() {
        @Override
        public AttendanceSession createFromParcel(Parcel in) {
            return new AttendanceSession(in);
        }

        @Override
        public AttendanceSession[] newArray(int size) {
            return new AttendanceSession[size];
        }
    };
}
