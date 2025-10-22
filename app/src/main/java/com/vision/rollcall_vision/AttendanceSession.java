package com.vision.rollcall_vision;

import android.os.Parcel;
import android.os.Parcelable;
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

    public AttendanceSession() {
        // Empty constructor for Firebase
    }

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

    // Getters
    public String getSessionId() { return sessionId; }
    public String getUserId() { return userId; }
    public String getUserName() { return userName; }
    public long getTimestamp() { return timestamp; }
    public int getTotalStudents() { return totalStudents; }
    public int getDetectedCount() { return detectedCount; }
    public boolean isMatch() { return isMatch; }
    public String getImageBase64() { return imageBase64; }
    public List<Student> getStudentList() { return studentList; }

    // Setters
    public void setSessionId(String sessionId) { this.sessionId = sessionId; }
    public void setUserId(String userId) { this.userId = userId; }
    public void setUserName(String userName) { this.userName = userName; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
    public void setTotalStudents(int totalStudents) { this.totalStudents = totalStudents; }
    public void setDetectedCount(int detectedCount) { this.detectedCount = detectedCount; }
    public void setMatch(boolean match) { isMatch = match; }
    public void setImageBase64(String imageBase64) { this.imageBase64 = imageBase64; }
    public void setStudentList(List<Student> studentList) { this.studentList = studentList; }

    @Override
    public int describeContents() {
        return 0;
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
    }

    @Override
    public String toString() {
        return "AttendanceSession{" +
                "sessionId='" + sessionId + '\'' +
                ", userId='" + userId + '\'' +
                ", userName='" + userName + '\'' +
                ", timestamp=" + timestamp +
                ", totalStudents=" + totalStudents +
                ", detectedCount=" + detectedCount +
                ", isMatch=" + isMatch +
                '}';
    }
}
