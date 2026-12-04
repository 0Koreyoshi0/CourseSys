package edu.course.dao;

import edu.course.model.Course;
import edu.course.model.StudentAccount;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 课程数据访问层。
 *
 * <p><b>本类是唯一允许接触数据库驱动、SQL 与连接配置的地方。</b>
 * Service、Controller 不得出现任何 JDBC 类型或表结构知识。</p>
 *
 * <p>连接配置来自 Tomcat 进程环境变量（指南 6.4）：</p>
 * <ul>
 *   <li>{@code COURSE_DB_URL}</li>
 *   <li>{@code COURSE_DB_USER}</li>
 *   <li>{@code COURSE_DB_PASSWORD}</li>
 * </ul>
 *
 * <p><b>构造时不建连接、不清库</b>：连接推迟到每次查询时现开现关，
 * 用完即还，绝不在 Servlet 请求之间共享可变的 Connection。</p>
 */
public class CourseDao {

    /** 环境变量名（指南 6.4 规定，不得改成别的名字）。 */
    private static final String ENV_URL = "COURSE_DB_URL";
    private static final String ENV_USER = "COURSE_DB_USER";
    private static final String ENV_PASSWORD = "COURSE_DB_PASSWORD";

    /**
     * 保持 public 无参构造。
     *
     * <p>刻意不做任何连接动作，也不校验环境变量是否存在 ——
     * 配置缺失要到真正查询时才暴露，并以 500 上报，而不是让容器启动失败。</p>
     */
    public CourseDao() {
        // 构造器留空是设计决定，见上文
    }

    // ------------------------------------------------------------------
    // 对外契约方法
    // ------------------------------------------------------------------

    /**
     * 按学号精确查询学生账号。
     *
     * <p>契约要点：</p>
     * <ul>
     *   <li>完整学号精确匹配，<b>区分大小写</b></li>
     *   <li>参数为 {@code null} 或空字符串时返回 {@code null}</li>
     *   <li><b>不验证密码</b>，密码比对是 Service 的职责</li>
     *   <li>查不到返回 {@code null}</li>
     * </ul>
     *
     * <p>MySQL 的 {@code utf8mb4_general_ci} 排序规则不区分大小写，
     * 所以这里用 {@code BINARY} 强制区分，避免 {@code 20260001} 与
     * {@code 2026o01} 之类的输入被错误放行。</p>
     *
     * @param studentId 学号，来自前端输入
     * @return 账号对象；不存在或参数非法时返回 {@code null}
     */
    public StudentAccount findStudentById(String studentId) {
        if (studentId == null || studentId.isEmpty()) {
            return null;
        }

        final String sql =
                "SELECT student_id, student_name, password "
              + "FROM student WHERE BINARY student_id = ?";

        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, studentId);

            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    return null;
                }
                return new StudentAccount(
                        rows.getString("student_id"),
                        rows.getString("student_name"),
                        rows.getString("password")
                );
            }

        } catch (SQLException e) {
            // 基础设施异常不得伪装成「找不到账号」，否则 Service 会误判为凭证错误
            throw new RuntimeException("查询学生账号失败", e);
        }
    }

    /**
     * 查询<b>全部</b>课程，包括已满员的课程。
     *
     * <p>按 {@code courseId} 升序；无数据返回空 List，<b>绝不返回 null</b>。
     * 返回的是不可修改副本，调用方改不动内部数据。</p>
     *
     * @return 全部课程（可能为空 List）
     */
    public List<Course> findAllCourses() {
        final String sql =
                "SELECT course_id, course_name, teacher_name, credits, capacity, remaining "
              + "FROM course ORDER BY course_id ASC";

        List<Course> courses = new ArrayList<>();

        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {

            while (rows.next()) {
                courses.add(new Course(
                        rows.getString("course_id"),
                        rows.getString("course_name"),
                        rows.getString("teacher_name"),
                        rows.getInt("credits"),
                        rows.getInt("capacity"),
                        rows.getInt("remaining")
                ));
            }

        } catch (SQLException e) {
            throw new RuntimeException("查询课程列表失败", e);
        }

        return Collections.unmodifiableList(courses);
    }

    // ------------------------------------------------------------------
    // 连接管理（私有，仅本类使用）
    // ------------------------------------------------------------------

    /**
     * 现开一个连接。
     *
     * <p>每次查询独立连接、try-with-resources 自动关闭，
     * 不存在跨请求共享的可变状态。</p>
     */
    private Connection openConnection() throws SQLException {
        String url = env(ENV_URL);
        String user = env(ENV_USER);
        String password = env(ENV_PASSWORD);

        if (url == null || url.isBlank()) {
            throw new SQLException("环境变量 " + ENV_URL + " 未配置");
        }

        ensureDriverLoaded(url);

        // MySQL 允许省略用户名密码（如免密本地实例），因此只在非空时传入
        if (user == null || user.isBlank()) {
            return DriverManager.getConnection(url);
        }
        return DriverManager.getConnection(url, user, password == null ? "" : password);
    }

    /**
     * 确保 JDBC 驱动已注册。
     *
     * <p>驱动 jar 位于 {@code WEB-INF/lib}，由 Web 应用的类加载器加载。
     * 在这种类加载器隔离的环境下，{@code META-INF/services/java.sql.Driver}
     * 的 SPI 自动发现并不总是生效，会出现
     * {@code No suitable driver found}。显式 {@code Class.forName} 是最可靠的做法。</p>
     *
     * <p>驱动类只在这里出现，SQL 方言以外的产品细节不会外泄到其他层。</p>
     */
    private static void ensureDriverLoaded(String url) throws SQLException {
        String driverClass = null;
        if (url.startsWith("jdbc:mysql:")) {
            driverClass = "com.mysql.cj.jdbc.Driver";
        } else if (url.startsWith("jdbc:mariadb:")) {
            driverClass = "org.mariadb.jdbc.Driver";
        } else if (url.startsWith("jdbc:postgresql:")) {
            driverClass = "org.postgresql.Driver";
        }

        if (driverClass == null) {
            return;   // 未知方言交给 SPI 机制处理
        }

        try {
            Class.forName(driverClass);
        } catch (ClassNotFoundException e) {
            throw new SQLException("JDBC 驱动未找到：" + driverClass, e);
        }
    }

    /** 读环境变量，空串按未配置处理。 */
    private static String env(String name) {
        String value = System.getenv(name);
        return (value == null || value.isBlank()) ? null : value;
    }
}
