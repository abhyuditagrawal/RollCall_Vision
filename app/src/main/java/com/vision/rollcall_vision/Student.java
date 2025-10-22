package com.vision.rollcall_vision;

import android.os.Parcel;
import android.os.Parcelable;

public class Student implements Parcelable {
    private int id;
    private String studentId;
    private String name;
    private String rollNumber;
    private String email;
    private String department;
    private String semester;
    private boolean isPresent;

    // Empty constructor for Firebase
    public Student() {
    }

    // Simple constructor (for backward compatibility)
    public Student(String studentId, String name) {
        this.studentId = studentId;
        this.name = name;
        this.rollNumber = studentId;
        this.isPresent = false;
    }

    // Full constructor (for database)
    public Student(int id, String name, String rollNumber, String email, String department, String semester) {
        this.id = id;
        this.name = name;
        this.rollNumber = rollNumber;
        this.studentId = rollNumber; // Use roll number as student ID
        this.email = email;
        this.department = department;
        this.semester = semester;
        this.isPresent = false;
    }

    protected Student(Parcel in) {
        id = in.readInt();
        studentId = in.readString();
        name = in.readString();
        rollNumber = in.readString();
        email = in.readString();
        department = in.readString();
        semester = in.readString();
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
    public int getId() { return id; }
    public String getStudentId() { return studentId; }
    public String getName() { return name; }
    public String getRollNumber() { return rollNumber; }
    public String getEmail() { return email; }
    public String getDepartment() { return department; }
    public String getSemester() { return semester; }
    public boolean isPresent() { return isPresent; }

    // Setters
    public void setId(int id) { this.id = id; }
    public void setStudentId(String studentId) { this.studentId = studentId; }
    public void setName(String name) { this.name = name; }
    public void setRollNumber(String rollNumber) { this.rollNumber = rollNumber; }
    public void setEmail(String email) { this.email = email; }
    public void setDepartment(String department) { this.department = department; }
    public void setSemester(String semester) { this.semester = semester; }
    public void setPresent(boolean present) { isPresent = present; }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeInt(id);
        dest.writeString(studentId);
        dest.writeString(name);
        dest.writeString(rollNumber);
        dest.writeString(email);
        dest.writeString(department);
        dest.writeString(semester);
        dest.writeByte((byte) (isPresent ? 1 : 0));
    }

    @Override
    public String toString() {
        return "Student{" +
                "id=" + id +
                ", studentId='" + studentId + '\'' +
                ", name='" + name + '\'' +
                ", rollNumber='" + rollNumber + '\'' +
                ", email='" + email + '\'' +
                ", department='" + department + '\'' +
                ", semester='" + semester + '\'' +
                ", isPresent=" + isPresent +
                '}';
    }
}
