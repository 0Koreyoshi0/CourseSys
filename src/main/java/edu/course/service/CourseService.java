package edu.course.service;

import edu.course.dao.CourseDao;
import edu.course.model.Course;
import edu.course.model.Student;
import edu.course.model.StudentAccount;

import java.util.ArrayList;
import java.util.List;

/**
 * 业务逻辑层。
 *
 * <p><b>纪律：</b>本类不引用任何 Servlet / HTTP / Session 类型，
 * 不返回 HTTP 状态码，不维护会话。它只处理业务规则。</p>
 *
 * <p>依赖的 DAO 由构造器传入，<b>不在内部自建</b>，
 * 这样 Controller 才是唯一决定用哪个 DAO 实现的地方。</p>
 */
public class CourseService {

    private final CourseDao dao;

    /**
     * @param dao 非 null 的数据访问对象
     */
    public CourseService(CourseDao dao) {
        if (dao == null) {
            throw new IllegalArgumentException("CourseDao 不能为 null");
        }
        this.dao = dao;
    }

    /**
     * 校验学生身份。
     *
     * <p>规则：</p>
     * <ul>
     *   <li>学号或密码任一为 {@code null} / 空白 → 返回 {@code null}</li>
     *   <li>按<b>原始字符串精确匹配</b>：不做大小写转换，不删中间空格</li>
     *   <li>成功返回 {@link Student}（<b>不含密码</b>）</li>
     *   <li>失败返回 {@code null}</li>
     * </ul>
     *
     * @param studentId 学号
     * @param password  密码
     * @return 通过验证的学生信息；失败为 {@code null}
     */
    public Student login(String studentId, String password) {
        if (isBlank(studentId) || isBlank(password)) {
            return null;
        }

        StudentAccount account = dao.findStudentById(studentId);
        if (account == null) {
            return null;
        }

        // 精确比较：区分大小写、保留原样，不使用 equalsIgnoreCase 或 trim
        if (!password.equals(account.password())) {
            return null;
        }

        // 关键：只向前返回 Student，密码字段绝不出 Service 层
        return new Student(account.studentId(), account.studentName());
    }

    /**
     * 取可选课程列表。
     *
     * <p>调用 DAO 拿全量（含满员），只保留 {@code remaining > 0} 的课程，
     * 并保持 DAO 给出的 {@code courseId} 升序，不重排。</p>
     *
     * @return 可修改的空列表或筛选结果，永不为 {@code null}
     */
    public List<Course> getAvailableCourses() {
        List<Course> all = dao.findAllCourses();

        // DAO 已保证非 null；仍兜底一次，防止未来换实现时出问题
        if (all == null || all.isEmpty()) {
            return new ArrayList<>();
        }

        List<Course> available = new ArrayList<>(all.size());
        for (Course course : all) {
            if (course.remaining() > 0) {
                available.add(course);
            }
        }
        return available;
    }

    /** {@code null} 或全空白都算无效。 */
    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
