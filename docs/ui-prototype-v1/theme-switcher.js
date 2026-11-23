/* Admin palette review switcher (prototype-only).
   URL: ?adminTheme=clay|amber|olive|teal, or use the floating control. */
(function () {
  var KEY = 'ym-proto-admin-theme';
  var THEMES = [
    { key: 'current', label: '当前', dot: '#24634f' },
    { key: 'clay', label: '陶土', dot: '#A9552F' },
    { key: 'amber', label: '琥珀', dot: '#9A661B' },
    { key: 'coffee', label: '咖啡', dot: '#6B4A32' },
    { key: 'rose', label: '玫瑰', dot: '#A64E63' },
    { key: 'olive', label: '橄榄', dot: '#4E6B3A' },
    { key: 'teal', label: '墨青', dot: '#2F5D62' },
    { key: 'ocean', label: '湖蓝', dot: '#2F6F86' },
    { key: 'indigo', label: '靛蓝', dot: '#3D4F8A' },
    { key: 'dusty', label: '雾蓝', dot: '#4A6B85' },
    { key: 'plum', label: '梅紫', dot: '#7A4A72' },
    { key: 'lavender', label: '薰紫', dot: '#6E5A8A' },
    { key: 'graphite', label: '石墨', dot: '#46565A' }
  ];
  var scheduled = false;

  function isValid(key) {
    return THEMES.some(function (item) { return item.key === key; });
  }

  function apply(key) {
    if (!isValid(key)) key = 'current';
    if (key === 'current') {
      document.documentElement.removeAttribute('data-admin-theme');
    } else {
      document.documentElement.setAttribute('data-admin-theme', key);
    }
    try { localStorage.setItem(KEY, key); } catch (error) { /* ignore */ }
    paint(key);
  }

  function paint(activeKey) {
    var host = document.getElementById('ym-admin-theme-switch');
    if (!host) return;
    var buttons = host.querySelectorAll('button[data-theme]');
    for (var i = 0; i < buttons.length; i += 1) {
      buttons[i].classList.toggle('is-active', buttons[i].getAttribute('data-theme') === activeKey);
    }
  }

  function syncVisibility() {
    var host = document.getElementById('ym-admin-theme-switch');
    if (!host) return;
    host.style.display = document.querySelector('.surface-platform, .surface-merchant') ? 'flex' : 'none';
  }

  function mount() {
    if (!document.body) return;
    if (document.getElementById('ym-admin-theme-switch')) {
      syncVisibility();
      return;
    }
    var host = document.createElement('div');
    host.id = 'ym-admin-theme-switch';
    var parts = ['<span class="ym-theme-label">后台配色</span>'];
    for (var i = 0; i < THEMES.length; i += 1) {
      parts.push(
        '<button type="button" data-theme="' + THEMES[i].key + '">' +
        '<i style="--dot:' + THEMES[i].dot + '"></i>' + THEMES[i].label +
        '</button>'
      );
    }
    host.innerHTML = parts.join('');
    host.addEventListener('click', function (event) {
      var button = event.target.closest('button[data-theme]');
      if (button) apply(button.getAttribute('data-theme'));
    });
    document.body.appendChild(host);
    paint(document.documentElement.getAttribute('data-admin-theme') || 'current');
    syncVisibility();
  }

  function scheduleSync() {
    if (scheduled) return;
    scheduled = true;
    requestAnimationFrame(function () {
      scheduled = false;
      mount();
      syncVisibility();
    });
  }

  var params = new URLSearchParams(window.location.search);
  var initial = params.get('adminTheme') || localStorage.getItem(KEY) || 'ocean';
  apply(initial);

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', mount);
  } else {
    mount();
  }

  window.addEventListener('hashchange', function () {
    window.setTimeout(scheduleSync, 60);
  });
  new MutationObserver(scheduleSync).observe(document.documentElement, {
    childList: true,
    subtree: true
  });
  window.__setAdminTheme = apply;
})();
