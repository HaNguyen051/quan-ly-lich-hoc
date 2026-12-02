package com.example.quanlylichhoc.data.model;

/**
 * Lịch thi - ứng với 1 dòng trong bảng "exams".
 */
public class Exam {

    private long id;
    private long subjectId;
    private String examDate;    // "yyyy-MM-dd"
    private String examTime;    // "HH:mm"
    private String room;
    private String examType;    // vd: "Giữa kỳ", "Cuối kỳ", "Vấn đáp"

    // Không lưu trong bảng exams, ExamDao tự điền bằng JOIN với subjects
    private String subjectName;

    public Exam() {
    }

    public Exam(long subjectId, String examDate, String examTime, String room, String examType) {
        this.subjectId = subjectId;
        this.examDate = examDate;
        this.examTime = examTime;
        this.room = room;
        this.examType = examType;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getSubjectId() { return subjectId; }
    public void setSubjectId(long subjectId) { this.subjectId = subjectId; }

    public String getExamDate() { return examDate; }
    public void setExamDate(String examDate) { this.examDate = examDate; }

    public String getExamTime() { return examTime; }
    public void setExamTime(String examTime) { this.examTime = examTime; }

    public String getRoom() { return room; }
    public void setRoom(String room) { this.room = room; }

    public String getExamType() { return examType; }
    public void setExamType(String examType) { this.examType = examType; }

    public String getSubjectName() { return subjectName; }
    public void setSubjectName(String subjectName) { this.subjectName = subjectName; }
}
