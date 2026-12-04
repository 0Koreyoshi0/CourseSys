/**
 * 课程页逻辑。
 *
 * 契约（实验指南 9.3）：
 *   GET ./api/courses
 *   200 SUCCESS      -> data 为课程数组
 *   401 UNAUTHORIZED -> 提示重新登录并回 index.html
 *   500 INTERNAL_ERROR
 *
 * 渲染一律用 textContent，不拼 HTML，避免返回值里的内容被当成标记执行。
 */
(function () {
  'use strict';

  var tbody = document.getElementById('courseRows');
  var toast = document.getElementById('toast');

  function setRow(colspan, text, className) {
    tbody.textContent = '';
    var tr = document.createElement('tr');
    var td = document.createElement('td');
    td.colSpan = colspan;
    td.className = className || 'empty';
    td.textContent = text;
    tr.appendChild(td);
    tbody.appendChild(tr);
  }

  function backToLogin(message) {
    setRow(6, message || '会话已失效，正在返回登录页…');
    window.setTimeout(function () { location.href = 'index.html'; }, 1500);
  }

  function renderCourses(courses) {
    tbody.textContent = '';

    if (!courses || courses.length === 0) {
      setRow(6, '暂无可选课程');
      return;
    }

    courses.forEach(function (c) {
      var tr = document.createElement('tr');

      [
        c.courseId,
        c.courseName,
        c.teacherName,
        String(c.credits),
        String(c.capacity)
      ].forEach(function (value) {
        var td = document.createElement('td');
        td.textContent = value == null ? '' : value;
        tr.appendChild(td);
      });

      // 剩余名额单独处理，带一个名额标签
      var tdRemain = document.createElement('td');
      var tag = document.createElement('span');
      tag.className = 'tag ok';
      tag.textContent = String(c.remaining);
      tdRemain.appendChild(tag);
      tr.appendChild(tdRemain);

      tbody.appendChild(tr);
    });
  }

  function load() {
    fetch('./api/courses', {
      headers: { 'Accept': 'application/json' },
      credentials: 'same-origin',
      cache: 'no-store'
    })
      .then(function (res) {
        return res.json()
          .catch(function () { return null; })
          .then(function (body) { return { status: res.status, body: body }; });
      })
      .then(function (r) {
        var body = r.body || {};

        if (r.status === 200 && body.code === 'SUCCESS') {
          renderCourses(body.data);
          return;
        }

        if (r.status === 401 || body.code === 'UNAUTHORIZED') {
          backToLogin('会话已失效，请重新登录');
          return;
        }

        setRow(6, '加载失败：' + (body.message || ('HTTP ' + r.status)));
        toast.hidden = false;
        toast.className = 'bad';
        toast.textContent = body.message || '服务器内部错误';
      })
      .catch(function () {
        setRow(6, '网络异常，无法获取课程数据');
      });
  }

  load();
})();
