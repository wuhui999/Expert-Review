/**
 * 主应用框架 - 侧边栏导航 + 页面路由
 */
const ROLE_MENUS = {
    ADMIN: ['dashboard', 'projects', 'users', 'scoring', 'statistics', 'profile'],
    EXPERT: ['dashboard', 'projects', 'scoring', 'statistics', 'profile'],
    USER: ['dashboard', 'projects', 'statistics', 'profile']
};

const MENU_CONFIG = {
    dashboard: { label: '仪表盘', icon: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="3" width="7" height="7" rx="1"/><rect x="14" y="3" width="7" height="7" rx="1"/><rect x="3" y="14" width="7" height="7" rx="1"/><rect x="14" y="14" width="7" height="7" rx="1"/></svg>', section: '主菜单' },
    projects: { label: '项目管理', icon: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M22 19a2 2 0 01-2 2H4a2 2 0 01-2-2V5a2 2 0 012-2h5l2 3h9a2 2 0 012 2z"/></svg>', section: '主菜单' },
    users: { label: '用户管理', icon: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M17 21v-2a4 4 0 00-4-4H5a4 4 0 00-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M23 21v-2a4 4 0 00-3-3.87M16 3.13a4 4 0 010 7.75"/></svg>', section: '主菜单' },
    scoring: { label: '评分管理', icon: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"/></svg>', section: '主菜单' },
    statistics: { label: '统计分析', icon: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="18" y1="20" x2="18" y2="10"/><line x1="12" y1="20" x2="12" y2="4"/><line x1="6" y1="20" x2="6" y2="14"/></svg>', section: '数据' },
    profile: { label: '个人中心', icon: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M20 21v-2a4 4 0 00-4-4H8a4 4 0 00-4 4v2"/><circle cx="12" cy="7" r="4"/></svg>', section: '设置' }
};

let currentPage = 'dashboard';
let unreadCount = 0;

function initApp() {
    if (!checkAuth()) return;
    const user = getCurrentUser();
    if (!user) { window.location.href = '/login.html'; return; }

    renderSidebar(user);
    renderHeader(user);
    loadUnreadCount();

    const hash = window.location.hash.replace('#', '') || 'dashboard';
    navigateTo(hash);
}

function renderSidebar(user) {
    const menus = ROLE_MENUS[user.role] || ROLE_MENUS.USER;
    let sections = {};
    menus.forEach(key => {
        const cfg = MENU_CONFIG[key];
        if (!sections[cfg.section]) sections[cfg.section] = [];
        sections[cfg.section].push({ key, ...cfg });
    });

    let navHtml = '';
    Object.entries(sections).forEach(([section, items]) => {
        navHtml += `<div class="nav-section"><div class="nav-section-title">${section}</div></div>`;
        items.forEach(item => {
            navHtml += `<div class="nav-item" data-page="${item.key}" onclick="navigateTo('${item.key}')">${item.icon}<span>${item.label}</span></div>`;
        });
    });

    document.getElementById('sidebarNav').innerHTML = navHtml;
}

function renderHeader(user) {
    const initial = (user.realName || user.username || '?')[0].toUpperCase();
    document.getElementById('headerUserName').textContent = user.realName || user.username;
    document.getElementById('headerUserRole').textContent = formatRoleText(user.role);
    document.getElementById('headerAvatar').textContent = initial;
}

function navigateTo(page) {
    const user = getCurrentUser();
    const menus = ROLE_MENUS[user.role] || ROLE_MENUS.USER;
    if (!menus.includes(page)) page = 'dashboard';

    currentPage = page;
    window.location.hash = page;

    document.querySelectorAll('.nav-item').forEach(item => {
        item.classList.toggle('active', item.dataset.page === page);
    });

    document.getElementById('pageTitle').textContent = MENU_CONFIG[page]?.label || '';

    const content = document.getElementById('pageContent');
    content.innerHTML = '<div class="page-loading"><div class="spinner"></div><span>加载中...</span></div>';

    // Load page content
    fetch(`/pages/${page}.html`)
        .then(r => {
            if (!r.ok) throw new Error('页面不存在');
            return r.text();
        })
        .then(html => {
            content.innerHTML = html;
            // Execute inline scripts
            content.querySelectorAll('script').forEach(oldScript => {
                if (oldScript.src) {
                    const newScript = document.createElement('script');
                    newScript.src = oldScript.src;
                    document.body.appendChild(newScript);
                    setTimeout(() => newScript.remove(), 100);
                } else {
                    try { (0, eval)(oldScript.textContent); } catch(e) { console.error('Script error:', e); }
                }
            });
        })
        .catch(() => {
            content.innerHTML = '<div class="empty-state"><h4>页面加载失败</h4><p>请刷新重试</p></div>';
        });
}

async function loadUnreadCount() {
    try {
        const res = await api.getUnreadCount();
        unreadCount = res.data || 0;
        const badge = document.getElementById('notifBadge');
        if (unreadCount > 0) {
            badge.textContent = unreadCount > 99 ? '99+' : unreadCount;
            badge.style.display = 'flex';
        } else {
            badge.style.display = 'none';
        }
    } catch (e) { /* silent */ }
}

function toggleUserDropdown() {
    document.getElementById('userDropdown').classList.toggle('show');
}

function logout() {
    clearAuth();
    showToast('已退出登录', 'info');
    setTimeout(() => { window.location.href = '/login.html'; }, 500);
}

// Close dropdowns on outside click
document.addEventListener('click', function(e) {
    if (!e.target.closest('.header-user') && !e.target.closest('.user-dropdown')) {
        const dd = document.getElementById('userDropdown');
        if (dd) dd.classList.remove('show');
    }
});

document.addEventListener('DOMContentLoaded', initApp);
