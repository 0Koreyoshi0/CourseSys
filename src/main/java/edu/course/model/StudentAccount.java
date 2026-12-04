package edu.course.model;

/**
 * 学生账号（含密码）。
 *
 * <p>公共契约类，包名、类名、字段、字段顺序与类型不得修改。</p>
 *
 * <p><b>仅用于 DAO 与 Service 之间传递账号信息。</b>
 * Service 登录成功后必须返回 {@link Student}，绝不能把这个对象或密码字段
 * 交给 Controller 或前端。</p>
 */
public record StudentAccount(
    String studentId,
    String studentName,
    String password
) {}
