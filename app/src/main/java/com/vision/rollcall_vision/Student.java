package com.vision.rollcall_vision;

import android.os.Parcel;
import android.os.Parcelable;

public class Student implements Parcelable {
    private String studentId;
    private String name;
    private boolean isPresent;

    public Student() {
        // Empty constructor for Firebase
    }

    public Student(String studentId, String name) {
        this.studentId = studentId;
        this.name = name;
        this.isPresent = false;
    }

    protected Student(Parcel in) {
        studentId = in.readString();
        name = in.readString();
        isPresent = in.readByte() != 0;
    }

    public static final Creator<Student> CREATOR = new Creator<Student>() {
        @Override
        public Student createFromParcel(Parcel in) {
            return new Student(in);
        }

        @Override
        public Student[] newArray(int size) {
            return new Student[size];
        }
    };

    // Getters
    public String getStudentId() { return studentId; }
    public String getName() { return name; }
    public boolean isPresent() { return isPresent; }

    // Setters
    public void setStudentId(String studentId) { this.studentId = studentId; }
    public void setName(String name) { this.name = name; }
    public void setPresent(boolean present) { isPresent = present; }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(studentId);
        dest.writeString(name);
        dest.writeByte((byte) (isPresent ? 1 : 0));
    }

    @Override
    public String toString() {
        return "Student{" +
                "studentId='" + studentId + '\'' +
                ", name='" + name + '\'' +
                ", isPresent=" + isPresent +
                '}';
    }
}
