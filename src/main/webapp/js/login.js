/**
 * 登录页逻辑。
 *
 * 契约（实验指南 9.2）：
 *   POST ./api/login
 *   Content-Type: application/x-www-form-urlencoded; charset=UTF-8
 *   studentId=...&password=...
 *
 *   200 SUCCESS                 -> 跳 courses.html
 *   401 INVALID_CREDENTIALS     -> 提示「学号或密码错误」
 *   400 INVALID_PARAMETER       -> 提示参数问题
 *   500 INTERNAL_ERROR          -> 提示服务器错误
 */
(function () {
  'use strict';

  var form = document.getElementById('loginForm');
  var idInput = document.getElementById('studentId');
  var pwdInput = document.getElementById('password');
  var btn = document.getElementById('submitBtn');
  var errorBox = document.getElementById('error');
  var errorText = document.getElementById('errorText');

  function showError(msg) {
    errorText.textContent = msg;
    errorBox.hidden = false;
  }

  function clearError() {
    errorBox.hidden = true;
    errorText.textContent = '';
  }

  form.addEventListener('submit', function (event) {
    event.preventDefault();
    clearError();

    var studentId = idInput.value.trim();
    var password = pwdInput.value;

    // 前端先挡一道，减少无意义的请求；真正的判定在后端
    if (!studentId || !password.trim()) {
      showError('学号和密码都不能为空');
      return;
    }

    btn.disabled = true;
    btn.textContent = '登录中…';

    fetch('./api/login', {
      method: 'POST',
      headers: { 'Content-Type': 'application/x-www-form-urlencoded; charset=UTF-8' },
      body: new URLSearchParams({ studentId: studentId, password: password }),
      credentials: 'same-origin'
    })
      .then(function (res) {
        return res.json()
          .catch(function () { return null; })
          .then(function (body) { return { status: res.status, body: body }; });
      })
      .then(function (r) {
        var body = r.body || {};
        if (r.status === 200 && body.code === 'SUCCESS') {
          location.href = 'courses.html';
          return;
        }
        if (body.code === 'INVALID_CREDENTIALS') {
          showError(body.message || '学号或密码错误');
        } else if (body.code === 'INVALID_PARAMETER') {
          showError(body.message || '学号和密码参数无效');
        } else if (body.code === 'INTERNAL_ERROR') {
          showError(body.message || '服务器内部错误');
        } else {
          showError('登录失败（HTTP ' + r.status + '）');
        }
      })
      .catch(function () {
        showError('网络异常，请检查服务是否已启动');
      })
      .finally(function () {
        btn.disabled = false;
        btn.textContent = '登 录';
      });
  });
})();
