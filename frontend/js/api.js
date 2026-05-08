/**
 * API请求封装 - 专家评审系统
 */
const API_BASE = '/api';

const recentMessages = new Set();

function showToast(message, type) {
    if (!message || recentMessages.has(message)) return;
    recentMessages.add(message);
    setTimeout(() => recentMessages.delete(message), 2000);

    const container = document.getElementById('toast-container') || createToastContainer();
    const toast = document.createElement('div');
    toast.className = `toast toast-${type}`;

    const icons = {
        success: '<svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><path d="M20 6L9 17l-5-5"/></svg>',
        error: '<svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="10"/><path d="M15 9l-6 6M9 9l6 6"/></svg>',
        warning: '<svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><path d="M10.29 3.86L1.82 18a2 2 0 001.71 3h16.94a2 2 0 001.71-3L13.71 3.86a2 2 0 00-3.42 0z"/><path d="M12 9v4M12 17h.01"/></svg>',
        info: '<svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="10"/><path d="M12 16v-4M12 8h.01"/></svg>'
    };

    toast.innerHTML = `${icons[type] || ''}
        <span>${message}</span>
        <button class="toast-close" onclick="this.parentElement.remove()">&times;</button>`;

    container.appendChild(toast);
    setTimeout(() => { if (toast.parentElement) toast.remove(); }, 3000);
}

function createToastContainer() {
    const container = document.createElement('div');
    container.id = 'toast-container';
    container.className = 'toast-container';
    document.body.appendChild(container);
    return container;
}

function showConfirm(title, message, onConfirm) {
    const overlay = document.createElement('div');
    overlay.className = 'confirm-overlay active';
    overlay.innerHTML = `
        <div class="confirm-dialog">
            <div class="icon">
                <svg viewBox="0 0 24 24" fill="none" stroke="#d97706" stroke-width="2">
                    <path d="M10.29 3.86L1.82 18a2 2 0 001.71 3h16.94a2 2 0 001.71-3L13.71 3.86a2 2 0 00-3.42 0z"/>
                    <path d="M12 9v4M12 17h.01"/>
                </svg>
            </div>
            <h3>${title}</h3>
            <p>${message}</p>
            <div class="btn-group">
                <button class="btn btn-outline" id="confirmCancel">取消</button>
                <button class="btn btn-danger" id="confirmOk">确定</button>
            </div>
        </div>`;
    document.body.appendChild(overlay);

    overlay.querySelector('#confirmCancel').onclick = () => overlay.remove();
    overlay.querySelector('#confirmOk').onclick = () => {
        overlay.remove();
        if (onConfirm) onConfirm();
    };
}

function getToken() {
    return localStorage.getItem('token');
}

function getCurrentUser() {
    const user = localStorage.getItem('user');
    return user ? JSON.parse(user) : null;
}

function setAuth(token, user) {
    localStorage.setItem('token', token);
    localStorage.setItem('user', JSON.stringify(user));
}

function clearAuth() {
    localStorage.removeItem('token');
    localStorage.removeItem('user');
}

function checkAuth() {
    const token = getToken();
    if (!token) {
        window.location.href = '/login.html';
        return false;
    }
    return true;
}

function request(url, options = {}) {
    const token = getToken();
    const headers = {
        'Content-Type': 'application/json'
    };

    if (token) {
        headers['Authorization'] = 'Bearer ' + token;
    }

    return $.ajax({
        url: API_BASE + url,
        type: options.method || 'GET',
        headers: headers,
        data: options.body || undefined,
        contentType: 'application/json',
        dataType: 'json'
    }).then(function(data) {
        if (data.code !== 200) {
            showToast(data.message || '操作失败', 'error');
            var error = new Error(data.message);
            error._isBusinessError = true;
            return $.Deferred().reject(error).promise();
        }
        return data;
    }).catch(function(jqXHR) {
        if (jqXHR && jqXHR._isBusinessError) {
            throw jqXHR;
        }
        if (jqXHR && jqXHR.status === 401) {
            showToast('登录已过期，请重新登录', 'error');
            clearAuth();
            setTimeout(function() { window.location.href = '/login.html'; }, 1500);
        } else if (jqXHR && jqXHR.status === 403) {
            showToast('没有访问权限', 'error');
        } else if (jqXHR && jqXHR.status === 0) {
            showToast('服务器连接失败，请稍后重试', 'error');
        } else if (jqXHR && jqXHR.responseJSON) {
            showToast(jqXHR.responseJSON.message || '操作失败', 'error');
        }
        var error = new Error(jqXHR && jqXHR.responseJSON ? jqXHR.responseJSON.message : '请求失败');
        error._isBusinessError = true;
        throw error;
    });
}

const api = {
    // Auth
    login: (data) => request('/auth/login', { method: 'POST', body: JSON.stringify(data) }),
    register: (data) => request('/auth/register', { method: 'POST', body: JSON.stringify(data) }),

    // Users
    getUsers: (params) => request(`/users?${new URLSearchParams(params)}`),
    getUser: (id) => request(`/users/${id}`),
    getCurrentUser: () => request('/users/me'),
    updateUser: (id, data) => request(`/users/${id}`, { method: 'PUT', body: JSON.stringify(data) }),
    updateProfile: (data) => request('/users/me', { method: 'PUT', body: JSON.stringify(data) }),
    changePassword: (data) => request('/users/me/password', { method: 'PUT', body: JSON.stringify(data) }),
    resetPassword: (id) => request(`/users/${id}/reset-password`, { method: 'PUT' }),
    deleteUser: (id) => request(`/users/${id}`, { method: 'DELETE' }),
    getExperts: () => request('/users/experts'),

    // Projects
    getProjects: (params) => request(`/projects?${new URLSearchParams(params)}`),
    getProject: (id) => request(`/projects/${id}`),
    createProject: (data) => request('/projects', { method: 'POST', body: JSON.stringify(data) }),
    updateProject: (id, data) => request(`/projects/${id}`, { method: 'PUT', body: JSON.stringify(data) }),
    deleteProject: (id) => request(`/projects/${id}`, { method: 'DELETE' }),
    batchUpdateStatus: (ids, status) => request('/projects/batch-status', { method: 'POST', body: JSON.stringify({ ids, status }) }),
    batchDelete: (ids) => request('/projects/batch-delete', { method: 'POST', body: JSON.stringify({ ids }) }),
    archiveProject: (id) => request(`/projects/${id}/archive`, { method: 'PUT' }),
    getTemplates: () => request('/projects/templates'),
    createFromTemplate: (templateId, name) => request('/projects/from-template', { method: 'POST', body: JSON.stringify({ templateId, name }) }),

    // Scores
    getScoreBoard: (projectId) => request(`/scores/board/${projectId}`),
    saveScore: (projectId, data) => request(`/scores/save/${projectId}`, { method: 'POST', body: JSON.stringify(data) }),
    submitScores: (projectId) => request(`/scores/submit/${projectId}`, { method: 'POST' }),
    getProjectScores: (projectId) => request(`/scores/project/${projectId}`),
    approveScore: (recordId) => request(`/scores/${recordId}/approve`, { method: 'PUT' }),
    rejectScore: (recordId, reason) => request(`/scores/${recordId}/reject`, { method: 'PUT', body: JSON.stringify({ reason }) }),
    getScoreHistory: (recordId) => request(`/scores/history/${recordId}`),

    // Statistics
    getDashboardStats: () => request('/statistics/dashboard'),
    getProjectStats: (projectId) => request(`/statistics/project/${projectId}`),
    getOverallStats: () => request('/statistics/overall'),
    getExpertWorkload: () => request('/statistics/expert-workload'),
    getScoringAlerts: () => request('/statistics/scoring-alerts'),

    // Notifications
    getNotifications: (params) => request(`/notifications?${new URLSearchParams(params)}`),
    getUnreadCount: () => request('/notifications/unread-count'),
    markAsRead: (id) => request(`/notifications/${id}/read`, { method: 'PUT' }),
    markAllAsRead: () => request('/notifications/read-all', { method: 'PUT' })
};

// Validation helpers
function validateEmail(email) {
    if (!email) return true;
    return /^[\w.-]+@[\w.-]+\.[a-zA-Z]{2,}$/.test(email);
}

function validatePhone(phone) {
    if (!phone) return true;
    return /^1[3-9]\d{9}$/.test(phone);
}

// Format helpers
function formatDate(dateStr) {
    if (!dateStr) return '-';
    const d = new Date(dateStr);
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')} ${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`;
}

function formatStatus(status) {
    const map = {
        'DRAFT': '<span class="badge badge-secondary">草稿</span>',
        'ACTIVE': '<span class="badge badge-primary">进行中</span>',
        'COMPLETED': '<span class="badge badge-success">已完成</span>',
        'ARCHIVED': '<span class="badge badge-info">已归档</span>',
        'PENDING': '<span class="badge badge-warning">待评审</span>',
        'IN_PROGRESS': '<span class="badge badge-primary">评审中</span>',
        'SUBMITTED': '<span class="badge badge-info">已提交</span>',
        'APPROVED': '<span class="badge badge-success">已审核</span>',
        'REJECTED': '<span class="badge badge-danger">已驳回</span>'
    };
    return map[status] || `<span class="badge badge-secondary">${status}</span>`;
}

function formatRole(role) {
    const map = {
        'ADMIN': '<span class="badge badge-danger">管理员</span>',
        'EXPERT': '<span class="badge badge-primary">专家</span>',
        'USER': '<span class="badge badge-secondary">普通用户</span>'
    };
    return map[role] || role;
}

function formatRoleText(role) {
    const map = { 'ADMIN': '管理员', 'EXPERT': '专家', 'USER': '普通用户' };
    return map[role] || role;
}

function escapeHtml(str) {
    if (!str) return '';
    const div = document.createElement('div');
    div.textContent = str;
    return div.innerHTML;
}

function renderPagination(containerId, current, total, size, callback) {
    const pages = Math.ceil(total / size);
    const container = document.getElementById(containerId);
    if (!container) return;

    let html = `<div class="pagination-info">共 ${total} 条，第 ${current}/${pages} 页</div>`;
    html += '<div class="pagination-btns">';
    html += `<button class="page-btn" ${current <= 1 ? 'disabled' : ''} onclick="${callback}(${current - 1})">&lt;</button>`;

    let start = Math.max(1, current - 2);
    let end = Math.min(pages, start + 4);
    if (end - start < 4) start = Math.max(1, end - 4);

    for (let i = start; i <= end; i++) {
        html += `<button class="page-btn ${i === current ? 'active' : ''}" onclick="${callback}(${i})">${i}</button>`;
    }

    html += `<button class="page-btn" ${current >= pages ? 'disabled' : ''} onclick="${callback}(${current + 1})">&gt;</button>`;
    html += '</div>';

    container.innerHTML = html;
}
