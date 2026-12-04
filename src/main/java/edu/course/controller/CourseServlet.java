package edu.course.controller;

import edu.course.dao.CourseDao;
import edu.course.model.Course;
import edu.course.service.CourseService;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.List;

/**
 * 课程接口：{@code GET /api/courses}。
 *
 * <p>响应契约（指南 9.3）：</p>
 * <ul>
 *   <li>200 SUCCESS：data 为可选课程数组（remaining &gt; 0），按 courseId 升序</li>
 *   <li>401 UNAUTHORIZED：未登录或会话失效</li>
 *   <li>500 INTERNAL_ERROR：数据库等内部异常，<b>不得返回空列表冒充</b></li>
 * </ul>
 *
 * <p>安全检查会话时使用 {@code getSession(false)}，<b>不会因为查身份而创建新会话</b>。</p>
 */
@WebServlet(name = "CourseServlet", urlPatterns = "/api/courses")
public class CourseServlet extends HttpServlet {

    private final CourseService service = new CourseService(new CourseDao());

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        try {
            // 只读取已有会话，不主动创建
            HttpSession session = request.getSession(false);
            String studentId = ApiResponse.currentStudentId(session);

            if (studentId == null) {
                ApiResponse.unauthorized(response);
                return;
            }

            List<Course> courses = service.getAvailableCourses();
            ApiResponse.success(response, "查询成功", coursesJson(courses));

        } catch (RuntimeException e) {
            getServletContext().log("课程接口内部错误", e);
            ApiResponse.internalError(response);
        }
    }

    // ------------------------------------------------------------------
    // JSON 拼装
    // ------------------------------------------------------------------

    /**
     * 课程数组。
     *
     * <p>整数字段输出为 JSON 数字（不加引号），字符串字段统一转义。
     * 空列表输出 {@code []}，由前端显示「暂无可选课程」。</p>
     */
    private static String coursesJson(List<Course> courses) {
        StringBuilder sb = new StringBuilder(512);
        sb.append('[');
        for (int i = 0; i < courses.size(); i++) {
            Course c = courses.get(i);
            if (i > 0) {
                sb.append(',');
            }
            sb.append('{')
              .append("\"courseId\":").append(ApiResponse.quote(c.courseId())).append(',')
              .append("\"courseName\":").append(ApiResponse.quote(c.courseName())).append(',')
              .append("\"teacherName\":").append(ApiResponse.quote(c.teacherName())).append(',')
              .append("\"credits\":").append(c.credits()).append(',')
              .append("\"capacity\":").append(c.capacity()).append(',')
              .append("\"remaining\":").append(c.remaining())
              .append('}');
        }
        sb.append(']');
        return sb.toString();
    }
}
