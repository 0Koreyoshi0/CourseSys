package edu.course.model;

/**
 * 学生公开信息（不含密码）。
 *
 * <p>公共契约类，包名、类名、字段、字段顺序与类型不得修改。</p>
 *
 * <p>Java 17 record 自动生成访问方法，注意是 {@code studentId()} 而不是 {@code getStudentId()}。</p>
 */
public record Student(
    String studentId,
    String studentName
) {}
