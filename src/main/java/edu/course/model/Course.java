package edu.course.model;

/**
 * 课程。
 *
 * <p>公共契约类，包名、类名、字段、字段顺序与类型不得修改。</p>
 *
 * <p>{@code remaining} 是剩余名额，可选条件统一为 {@code remaining > 0}。</p>
 */
public record Course(
    String courseId,
    String courseName,
    String teacherName,
    int credits,
    int capacity,
    int remaining
) {}
