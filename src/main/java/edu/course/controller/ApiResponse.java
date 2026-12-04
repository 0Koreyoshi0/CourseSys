package edu.course.controller;

import edu.course.model.Student;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.io.PrintWriter;

/**
 * Controller 层的响应辅助。
 *
 * <p>只放两个 Servlet 共用的「写 JSON」与「拼 JSON 转义」逻辑，
 * <b>不含任何业务规则</b>，因此仍属于 Controller 层的私有辅助代码。</p>
 */
final class ApiResponse {

    /** Session 中保存学号的属性名（指南 8.2 统一规定）。 */
    static final String ATTR_STUDENT_ID = "studentId";

    private ApiResponse() {
    }

    // ------------------------------------------------------------------
    // 固定响应体
    // ------------------------------------------------------------------

    static void success(HttpServletResponse response, String message, String dataJson)
            throws IOException {
        writeJson(response, HttpServletResponse.SC_OK,
                "{\"code\":\"SUCCESS\",\"message\":" + quote(message)
                        + ",\"data\":" + dataJson + "}");
    }

    static void unauthorized(HttpServletResponse response) throws IOException {
        writeJson(response, HttpServletResponse.SC_UNAUTHORIZED,
                errorBody("UNAUTHORIZED", "请先登录"));
    }

    static void invalidCredentials(HttpServletResponse response) throws IOException {
        writeJson(response, HttpServletResponse.SC_UNAUTHORIZED,
                errorBody("INVALID_CREDENTIALS", "学号或密码错误"));
    }

    static void invalidParameter(HttpServletResponse response, String message) throws IOException {
        writeJson(response, HttpServletResponse.SC_BAD_REQUEST,
                errorBody("INVALID_PARAMETER", message));
    }

    static void internalError(HttpServletResponse response) throws IOException {
        writeJson(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                errorBody("INTERNAL_ERROR", "服务器内部错误"));
    }

    private static String errorBody(String code, String message) {
        return "{\"code\":" + quote(code)
                + ",\"message\":" + quote(message)
                + ",\"data\":null}";
    }

    // ------------------------------------------------------------------
    // 基础 IO
    // ------------------------------------------------------------------

    static void writeJson(HttpServletResponse response, int status, String json)
            throws IOException {
        response.setStatus(status);
        response.setContentType("application/json; charset=UTF-8");
        response.setHeader("Cache-Control", "no-store");
        PrintWriter out = response.getWriter();
        out.write(json);
        out.flush();
    }

    /**
     * 读取会话中的已登录学号。
     *
     * <p>{@code request.getSession(false)}：<b>绝不为了检查身份而创建新会话</b>。
     * 只有会话存在且 {@code studentId} 是非空 String 才认为已登录。</p>
     */
    static String currentStudentId(HttpSession session) {
        if (session == null) {
            return null;
        }
        Object value = session.getAttribute(ATTR_STUDENT_ID);
        if (value instanceof String id && !id.isBlank()) {
            return id;
        }
        return null;
    }

    /** 由 Student 拼出登录成功时的 data 对象。 */
    static String studentJson(Student student) {
        return "{\"studentId\":" + quote(student.studentId())
                + ",\"studentName\":" + quote(student.studentName()) + "}";
    }

    // ------------------------------------------------------------------
    // 极简 JSON 字符串转义（指南禁止引入 JSON 库）
    // ------------------------------------------------------------------

    /** 输出带引号的合法 JSON 字符串。 */
    static String quote(String raw) {
        if (raw == null) {
            return "null";
        }
        StringBuilder sb = new StringBuilder(raw.length() + 16);
        sb.append('"');
        for (int i = 0; i < raw.length(); i++) {
            char ch = raw.charAt(i);
            switch (ch) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (ch < 0x20) {
                        sb.append(String.format("\\u%04x", (int) ch));
                    } else {
                        sb.append(ch);
                    }
                }
            }
        }
        sb.append('"');
        return sb.toString();
    }
}
