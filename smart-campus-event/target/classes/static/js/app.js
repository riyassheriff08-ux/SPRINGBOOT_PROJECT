// ============================================
// Smart Campus Event Management System - JS
// ============================================

// Theme Toggle
function initTheme() {
    const saved = localStorage.getItem('theme') || 'light';
    document.documentElement.setAttribute('data-theme', saved);
    updateToggleIcon(saved);
}

function toggleTheme() {
    const current = document.documentElement.getAttribute('data-theme');
    const next = current === 'dark' ? 'light' : 'dark';
    document.documentElement.setAttribute('data-theme', next);
    localStorage.setItem('theme', next);
    updateToggleIcon(next);
}

function updateToggleIcon(theme) {
    const btn = document.getElementById('themeToggle');
    if (btn) {
        btn.innerHTML = theme === 'dark' ? '☀️ Light' : '🌙 Dark';
    }
}

// Mobile Sidebar
function toggleSidebar() {
    const sidebar = document.querySelector('.sidebar');
    const overlay = document.querySelector('.overlay-bg');
    sidebar.classList.toggle('open');
    overlay.classList.toggle('show');
}

// Auto-dismiss alerts
function initAlerts() {
    document.querySelectorAll('.alert').forEach(alert => {
        setTimeout(() => {
            alert.style.opacity = '0';
            alert.style.transform = 'translateY(-10px)';
            setTimeout(() => alert.remove(), 300);
        }, 5000);
    });
}

// Calendar rendering
function renderCalendar(events) {
    const container = document.getElementById('calendarGrid');
    if (!container) return;

    const now = new Date();
    const year = now.getFullYear();
    const month = now.getMonth();
    const firstDay = new Date(year, month, 1).getDay();
    const daysInMonth = new Date(year, month + 1, 0).getDate();
    const today = now.getDate();

    // Update month display
    const monthNames = ['January','February','March','April','May','June',
                        'July','August','September','October','November','December'];
    const monthDisplay = document.getElementById('calendarMonth');
    if (monthDisplay) {
        monthDisplay.textContent = monthNames[month] + ' ' + year;
    }

    let html = '';
    // Day headers
    ['Sun','Mon','Tue','Wed','Thu','Fri','Sat'].forEach(d => {
        html += '<div class="calendar-header">' + d + '</div>';
    });

    // Empty cells
    for (let i = 0; i < firstDay; i++) {
        html += '<div class="calendar-day" style="opacity:0.3"></div>';
    }

    // Days
    for (let day = 1; day <= daysInMonth; day++) {
        const isToday = day === today ? ' today' : '';
        html += '<div class="calendar-day' + isToday + '">';
        html += '<div class="day-number">' + day + '</div>';

        if (events) {
            events.forEach(evt => {
                const evtDate = new Date(evt.date);
                if (evtDate.getDate() === day && evtDate.getMonth() === month && evtDate.getFullYear() === year) {
                    html += '<a href="/events/' + evt.id + '" class="cal-event">' + evt.name + '</a>';
                }
            });
        }

        html += '</div>';
    }

    container.innerHTML = html;
}

// Confirmation dialogs
function confirmDelete(eventName) {
    return confirm('Are you sure you want to delete "' + eventName + '"? This action cannot be undone.');
}

function confirmCancel() {
    return confirm('Are you sure you want to cancel your registration?');
}

// Initialize
document.addEventListener('DOMContentLoaded', function() {
    initTheme();
    initAlerts();

    // Overlay click to close sidebar
    const overlay = document.querySelector('.overlay-bg');
    if (overlay) {
        overlay.addEventListener('click', toggleSidebar);
    }

    // Animate elements on scroll
    const observer = new IntersectionObserver((entries) => {
        entries.forEach(entry => {
            if (entry.isIntersecting) {
                entry.target.classList.add('animate-in');
            }
        });
    }, { threshold: 0.1 });

    document.querySelectorAll('.event-card, .stat-card, .card').forEach(el => {
        observer.observe(el);
    });
});
