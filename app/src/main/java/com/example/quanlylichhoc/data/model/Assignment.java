package com.example.quanlylichhoc.data.model;

/**
 * Bài tập / deadline - ứng với 1 dòng trong bảng "assignments".
 */
public class Assignment {

    private long id;
    private long subjectId;
    private String title;
    private String deadline;    // "yyyy-MM-dd HH:mm"
    private boolean done;       // trong CSDL lưu INTEGER 0/1

    // Không lưu trong bảng assignments, AssignmentDao tự điền bằng JOIN với subjects
    private String subjectName;

    public Assignment() {
    }

    public Assignment(long subjectId, String title, String deadline) {
        this.subjectId = subjectId;
        this.title = title;
        this.deadline = deadline;
        this.done = false;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getSubjectId() { return subjectId; }
    public void setSubjectId(long subjectId) { this.subjectId = subjectId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDeadline() { return deadline; }
    public void setDeadline(String deadline) { this.deadline = deadline; }

    public boolean isDone() { return done; }
    public void setDone(boolean done) { this.done = done; }

    public String getSubjectName() { return subjectName; }
    public void setSubjectName(String subjectName) { this.subjectName = subjectName; }
}
