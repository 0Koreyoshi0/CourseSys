package edu.course.controller;

import edu.course.dao.CourseDao;
import edu.course.model.Student;
import edu.course.service.CourseService;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

/**
 * 登录接口：{@code POST /api/login}。
 *
 * <p>只做 HTTP 语义：参数解析、Session 管理、状态码与 JSON 输出。
 * <b>不比对密码，不调用 DAO</b> —— 业务全部交给 {@link CourseService}。</p>
 *
 * <p>响应契约（指南 9.2）：</p>
 * <ul>
 *   <li>200 SUCCESS：建立会话，data 为 {@code {studentId, studentName}}</li>
 *   <li>401 INVALID_CREDENTIALS：学号不存在与密码错误共用一个错误</li>
 *   <li>400 INVALID_PARAMETER：内容类型错、缺参、空白、重复参数、带查询串</li>
 *   <li>500 INTERNAL_ERROR：数据库等内部异常</li>
 * </ul>
 */
@WebServlet(name = "LoginServlet", urlPatterns = "/api/login")
public class LoginServlet extends HttpServlet {

    /** Session 最大不活动时间（秒），指南统一 1800。 */
    private static final int SESSION_TIMEOUT_SECONDS = 1800;

    /** Controller 负责依赖组装：构造一次，所有请求复用同一个无状态 Service。 */
    private final CourseService service = new CourseService(new CourseDao());

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        // 必须在读取任何参数之前设置编码，否则中文会按 ISO-8859-1 解析
        request.setCharacterEncoding("UTF-8");

        try {
            // ---- 1) 参数合法性 ----
            if (request.getQueryString() != null) {
                ApiResponse.invalidParameter(response, "学号和密码参数无效");
                return;
            }
            if (!isFormUrlEncoded(request)) {
                ApiResponse.invalidParameter(response, "学号和密码参数无效");
                return;
            }
            if (isRepeated(request, "studentId") || isRepeated(request, "password")) {
                ApiResponse.invalidParameter(response, "学号和密码参数无效");
                return;
            }

            String studentId = request.getParameter("studentId");
            String password = request.getParameter("password");

            if (isBlank(studentId) || isBlank(password)) {
                ApiResponse.invalidParameter(response, "学号和密码参数无效");
                return;
            }

            // ---- 2) 业务校验 ----
            Student student = service.login(studentId, password);

            if (student == null) {
                invalidateSession(request);
                ApiResponse.invalidCredentials(response);
                return;
            }

            // ---- 3) 成功：旧会话失效后重建，防止会话固定 ----
            invalidateSession(request);
            HttpSession session = request.getSession(true);
            session.setMaxInactiveInterval(SESSION_TIMEOUT_SECONDS);
            session.setAttribute(ApiResponse.ATTR_STUDENT_ID, student.studentId());

            ApiResponse.success(response, "登录成功", ApiResponse.studentJson(student));

        } catch (RuntimeException e) {
            // 基础设施异常一律 500，绝不伪装成凭证错误
            invalidateSession(request);
            getServletContext().log("登录接口内部错误", e);
            ApiResponse.internalError(response);
        }
    }

    // ------------------------------------------------------------------
    // 参数辅助
    // ------------------------------------------------------------------

    private static boolean isFormUrlEncoded(HttpServletRequest request) {
        String contentType = request.getContentType();
        return contentType != null
                && contentType.toLowerCase().startsWith("application/x-www-form-urlencoded");
    }

    /** 同名参数出现多次即视为重复。 */
    private static boolean isRepeated(HttpServletRequest request, String name) {
        String[] values = request.getParameterValues(name);
        return values != null && values.length > 1;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    /** 令现有会话失效；登录失败与内部异常时同样调用，确保不留有效登录态。 */
    private static void invalidateSession(HttpServletRequest request) {
        HttpSession old = request.getSession(false);
        if (old != null) {
            try {
                old.invalidate();
            } catch (IllegalStateException ignored) {
                // 已被并发请求失效，忽略即可
            }
        }
    }
}
