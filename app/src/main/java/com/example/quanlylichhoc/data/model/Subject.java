package com.example.quanlylichhoc.data.model;

/**
 * Môn học - ứng với 1 dòng trong bảng "subjects".
 */
public class Subject {

    private long id;
    private String name;
    private String teacher;
    private String color;   // mã màu dạng "#1F7A6C", dùng để tô chấm màu trên thời khóa biểu
    private String note;

    public Subject() {
    }

    public Subject(String name, String teacher, String color, String note) {
        this.name = name;
        this.teacher = teacher;
        this.color = color;
        this.note = note;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getTeacher() { return teacher; }
    public void setTeacher(String teacher) { this.teacher = teacher; }

    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }

    /** Để Spinner/ArrayAdapter hiển thị tên môn. */
    @Override
    public String toString() {
        return name;
    }
}
