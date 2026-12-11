/*
 * Batared UI Extend (2.2.0 r4)
 *
 * 1. 在首页右上角三条横线菜单（#small-more-info）里，
 *    紧挨「深色模式」下方插入一个「通用设置(Batared)」入口，点击调原生设置页。
 *    r3：改名为「通用设置」；只保留文字，移除克隆来的主题切换图标组（.component）。
 *    —— r2 修复：菜单是 v-if 条件渲染，关闭再打开时 .information-pad 被 Vue
 *       销毁重建，注入项会被清掉。改为「每次按 DOM 实况检查 + 持续维护」，
 *       不再用一次性布尔标记。
 * 2. 屏幕顶部下滑刷新：复用网页右下角刷新悬浮球（div.reload）的点击逻辑。
 *    r4：把刷新函数挂到 window.__bataredRefresh，供原生「点底栏首页刷新」调用
 *        （网页那个刷新悬浮球已经在首页隐藏了）。
 * 3. r5：暴露 window.__bataredHandleBack，原生返回键先问它——详情页点开图片后按返回，
 *    原来直接 goBack 会跳回首页（查看器不是 history 条目），现在先关查看器、留在详情页。
 */
(function () {
    if (window.__bataredUiExtendVersion === '2.2.0-r5') {
        return;
    }
    window.__bataredUiExtendVersion = '2.2.0-r5';

    var bridge = function () {
        return window.XhsNativeBridge || null;
    };

    function log(message) {
        try {
            var b = bridge();
            if (b && b.log) {
                b.log('UIExtend: ' + message);
            }
        } catch (e) {
        }
    }

    /* ============ 1. 设置入口注入到网页菜单（持续维护） ============ */

    var MENU_FLAG = 'data-batared-settings-item';

    function findMenuPad() {
        var root = document.getElementById('small-more-info');
        if (!root) {
            return null;
        }
        return root.querySelector('.information-pad') || root;
    }

    function findDarkModeItem(pad) {
        var items = pad.querySelectorAll('.menu-item[data-name]');
        for (var i = 0; i < items.length; i++) {
            var name = items[i].getAttribute('data-name') || '';
            if (name.indexOf('深色') >= 0 || name.indexOf('夜间') >= 0) {
                return items[i];
            }
        }
        return null;
    }

    /* 把克隆项里的文字换成「通用设置」，保留官方样式骨架 */
    function replaceText(node, words) {
        if (!node) {
            return;
        }
        if (node.nodeType === 3) {
            var value = node.nodeValue || '';
            for (var i = 0; i < words.length; i++) {
                value = value.split(words[i]).join('通用设置');
            }
            node.nodeValue = value;
            return;
        }
        if (node.nodeType === 1
                && (node.tagName === 'SCRIPT' || node.tagName === 'STYLE')) {
            return;
        }
        for (var j = 0; j < node.childNodes.length; j++) {
            replaceText(node.childNodes[j], words);
        }
    }

    /* 去掉克隆项里从「深色模式」带过来的主题切换图标组（.component / .icon / svg）。
       深色模式项本身是 customComponent，右侧那几个图标（系统/浅色/深色切换器）
       在 .component 容器里；菜单普通项的箭头在 .icon 里。这里全部移除，
       只保留纯文字标签，避免误把「深色模式」的图标显示到「通用设置」上。 */
    function stripIcons(root) {
        if (!root) {
            return;
        }
        var selectors = ['.component', '.icon', 'svg', '[class*="theme"]', '[class*="mode-desc"]'];
        for (var s = 0; s < selectors.length; s++) {
            var found = root.querySelectorAll(selectors[s]);
            for (var i = 0; i < found.length; i++) {
                var n = found[i];
                if (n && n.parentNode) {
                    n.parentNode.removeChild(n);
                }
            }
        }
    }

    function bindSettingsClick(item) {
        item.addEventListener('click', function (event) {
            event.preventDefault();
            event.stopPropagation();
            try {
                var b = bridge();
                if (b && b.openSettings) {
                    b.openSettings();
                }
            } catch (e) {
            }
        }, false);
    }

    function injectSettingsItem() {
        try {
            var pad = findMenuPad();
            if (!pad) {
                return false;
            }
            /* 关键：以 DOM 实况为准，而不是一次性布尔标记 */
            var existing = pad.querySelector('[' + MENU_FLAG + ']');
            if (existing && existing.parentNode) {
                return true;
            }
            var darkItem = findDarkModeItem(pad);
            if (!darkItem || !darkItem.parentNode) {
                return false;
            }

            /* 克隆深色模式项，保证与官方菜单样式完全一致 */
            var item = darkItem.cloneNode(true);
            item.setAttribute(MENU_FLAG, '1');
            item.setAttribute('data-name', 'Batared通用设置');
            item.removeAttribute('id');
            replaceText(item, ['深色模式', '深色浏览', '夜间模式', '深色']);
            /* 移除主题切换器图标组，只留「通用设置」纯文字 */
            stripIcons(item);
            bindSettingsClick(item);

            darkItem.parentNode.insertBefore(item, darkItem.nextSibling);
            log('settings item injected below dark mode');
            return true;
        } catch (e) {
            return false;
        }
    }

    /* ============ 2. 顶部下滑刷新 ============ */

    function pullEnabled() {
        try {
            var b = bridge();
            if (b && typeof b.isPullRefreshEnabled === 'function') {
                return !!b.isPullRefreshEnabled();
            }
        } catch (e) {
        }
        return true;
    }

    var THRESHOLD = 90;
    var startY = 0;
    var startX = 0;
    var tracking = false;
    var pulling = false;
    var refreshing = false;
    var hintNode = null;

    function scrollRoot() {
        var candidates = [];
        try {
            candidates.push(document.scrollingElement || document.documentElement);
            candidates.push(document.body);
        } catch (e) {
        }
        var ids = ['global', 'mfContainer'];
        for (var i = 0; i < ids.length; i++) {
            var n = document.getElementById(ids[i]);
            if (n) {
                candidates.push(n);
            }
        }
        var classes = ['feeds-page', 'note-scroller', 'channel-container', 'scroll-container'];
        for (var j = 0; j < classes.length; j++) {
            Array.prototype.push.apply(
                    candidates,
                    Array.prototype.slice.call(document.querySelectorAll('.' + classes[j])));
        }
        return candidates;
    }

    function atTop() {
        var roots = scrollRoot();
        for (var i = 0; i < roots.length; i++) {
            var el = roots[i];
            if (!el) {
                continue;
            }
            if ((el.scrollTop || 0) > 6) {
                return false;
            }
        }
        return true;
    }

    function ensureHint() {
        if (hintNode && hintNode.parentNode) {
            return hintNode;
        }
        hintNode = document.createElement('div');
        hintNode.setAttribute('data-batared-pull-hint', '1');
        hintNode.textContent = '释放刷新';
        hintNode.style.cssText = 'position:fixed;left:0;right:0;top:0;z-index:2147483647;'
                + 'height:0;display:flex;align-items:center;justify-content:center;'
                + 'background:#ff2442;color:#fff;font-size:14px;font-weight:600;'
                + 'overflow:hidden;transition:height .15s ease;pointer-events:none;';
        (document.body || document.documentElement).appendChild(hintNode);
        return hintNode;
    }

    function showHint(progress) {
        var hint = ensureHint();
        var height = Math.max(0, Math.min(48, progress * 48));
        hint.style.height = height + 'px';
    }

    function hideHint() {
        if (hintNode && hintNode.parentNode) {
            hintNode.style.height = '0px';
        }
    }

    function clickWebReload() {
        try {
            var reload = document.querySelector('.reload, .reload-float, [class*="reload"]');
            if (reload && typeof reload.click === 'function') {
                reload.click();
                return true;
            }
        } catch (e) {
        }
        return false;
    }

    function doRefresh() {
        if (refreshing) {
            return;
        }
        refreshing = true;
        /* 2.2.0：刷新时让悬浮底栏弹回（上滑隐藏后的场景） */
        try {
            var nb = bridge();
            if (nb && typeof nb.onPageScrollDirection === 'function') {
                nb.onPageScrollDirection(false);
            }
        } catch (e) {
        }
        var usedWeb = clickWebReload();
        if (!usedWeb) {
            try {
                var b = bridge();
                if (b && b.reloadPage) {
                    b.reloadPage();
                }
            } catch (e) {
            }
        }
        log('pull refresh -> ' + (usedWeb ? 'web .reload' : 'native reload'));
        setTimeout(function () {
            refreshing = false;
        }, 1200);
    }

    /* r4：原生「点底栏首页刷新」直接调这个（网页右下角刷新球在首页被隐藏了） */
    try {
        window.__bataredRefresh = function () {
            refreshing = false;
            doRefresh();
            return true;
        };
    } catch (e) {
    }

    function onTouchStart(event) {
        if (!pullEnabled() || refreshing || !event.touches || event.touches.length !== 1) {
            return;
        }
        var touch = event.touches[0];
        startY = touch.clientY;
        startX = touch.clientX;
        tracking = atTop();
        pulling = false;
    }

    function onTouchMove(event) {
        if (!tracking || refreshing || !event.touches || event.touches.length !== 1) {
            return;
        }
        var touch = event.touches[0];
        var deltaY = touch.clientY - startY;
        var deltaX = Math.abs(touch.clientX - startX);
        if (deltaY <= 0 || deltaX > deltaY * 0.8) {
            if (pulling) {
                pulling = false;
                hideHint();
            }
            return;
        }
        pulling = true;
        showHint(Math.min(1, deltaY / THRESHOLD));
    }

    function onTouchEnd() {
        if (!tracking) {
            return;
        }
        tracking = false;
        if (pulling) {
            pulling = false;
            hideHint();
            doRefresh();
        }
    }

    try {
        document.addEventListener('touchstart', onTouchStart, {passive: true});
        document.addEventListener('touchmove', onTouchMove, {passive: true});
        document.addEventListener('touchend', onTouchEnd, {passive: true});
        document.addEventListener('touchcancel', onTouchEnd, {passive: true});
    } catch (e) {
    }

    /* ============ 3. 返回键：先关浮层，再交给原生退回上一页 ============
       r5：详情页点开图片后按返回，原来直接 goBack 到首页（图片查看器不是 history 条目）。
       现在原生先问这里：能关就关掉并停在详情页，关不掉才真的后退。 */

    var VIEWER_SKIP = /note-slider|slider|thumbnail|avatar|icon|emoji|logo|badge|comment/i;
    var CLOSE_HINT = /close|Close|关闭/i;

    function hasCloseControl(el) {
        try {
            var nodes = el.querySelectorAll('[class],[aria-label],[title]');
            for (var i = 0; i < nodes.length && i < 400; i++) {
                var n = nodes[i];
                var key = String(n.className || '') + ' '
                        + String(n.getAttribute('aria-label') || '') + ' '
                        + String(n.getAttribute('title') || '');
                if (CLOSE_HINT.test(key)) {
                    return true;
                }
                var text = String(n.textContent || '').trim();
                if (text === '×' || text === '✕' || text === '✖' || text === 'X') {
                    return true;
                }
            }
        } catch (e) {
        }
        return false;
    }

    /* 最稳的一路：从屏幕中心命中的节点往上找「全屏 + 含图片 + 有关闭控件」的那层。
       站点给查看器的 class 名千变万化，几何 + 关闭控件比类名靠谱。 */
    function viewerAtPoint() {
        var vw = window.innerWidth || 360;
        var vh = window.innerHeight || 640;
        var el;
        try {
            el = document.elementFromPoint(vw * 0.5, vh * 0.45);
        } catch (e) {
            return null;
        }
        var guard = 0;
        while (el && el !== document.body && el !== document.documentElement && guard++ < 14) {
            if (el.id === 'batared-media-viewer' || el.id === 'batared-fullscreen-video') {
                return null;
            }
            var cs;
            try {
                cs = window.getComputedStyle(el);
            } catch (e2) {
                return null;
            }
            if ((cs.position === 'fixed' || cs.position === 'absolute')
                    && cs.display !== 'none' && cs.visibility !== 'hidden') {
                var r = el.getBoundingClientRect();
                if (r && r.width >= vw * 0.8 && r.height >= vh * 0.7) {
                    if (el.querySelector('img,video') && hasCloseControl(el)) {
                        log('back: viewer found by geometry (' + String(el.className || '').slice(0, 40) + ')');
                        return el;
                    }
                }
            }
            el = el.parentElement;
        }
        return null;
    }

    /* 站点自己的图片查看器：fixed/absolute、覆盖大半屏、里面有一张大图 */
    function findSiteViewer() {
        var nodes;
        try {
            nodes = document.querySelectorAll(
                    '[class*="viewer"],[class*="Viewer"],[class*="lightbox"],[class*="Lightbox"],'
                    + '[class*="image-modal"],[class*="imageModal"],[class*="preview-mask"],'
                    + '[id*="viewer"],[id*="lightbox"]');
        } catch (e) {
            return null;
        }
        var vw = window.innerWidth || 360;
        var vh = window.innerHeight || 640;
        for (var i = 0; i < nodes.length; i++) {
            var el = nodes[i];
            if (!el || el.nodeType !== 1) {
                continue;
            }
            if (el.id === 'batared-media-viewer' || el.id === 'batared-fullscreen-video'
                    || (el.closest && el.closest('#batared-media-viewer'))) {
                continue;
            }
            var key = String(el.className || '') + ' ' + String(el.id || '');
            if (VIEWER_SKIP.test(key)) {
                continue;
            }
            var cs;
            try {
                cs = window.getComputedStyle(el);
            } catch (e2) {
                continue;
            }
            if (cs.display === 'none' || cs.visibility === 'hidden') {
                continue;
            }
            if (cs.position !== 'fixed' && cs.position !== 'absolute') {
                continue;
            }
            var r;
            try {
                r = el.getBoundingClientRect();
            } catch (e3) {
                continue;
            }
            if (!r || r.width < vw * 0.7 || r.height < vh * 0.6) {
                continue;
            }
            var img = el.querySelector('img');
            if (!img) {
                continue;
            }
            var ir = img.getBoundingClientRect();
            if (!ir || ir.width < vw * 0.4 || ir.height < vh * 0.2) {
                continue;
            }
            return el;
        }
        return null;
    }

    /* 同一个查看器第一次按返回只走「正常关闭」；若第二次按下它还没消失，才做视觉隐藏兜底。
       这样不会因为 Vue 卸载晚一拍就把站点节点强行 display:none。 */
    var lastViewer = null;
    var lastViewerAt = 0;

    function clickCloseControl(viewer) {
        var selectors = ['.close', '.close-btn', '.close-btn-wrapper',
            '[class*="close"]', '[class*="Close"]', 'svg[class*="close"]'];
        for (var i = 0; i < selectors.length; i++) {
            var btn;
            try {
                btn = viewer.querySelector(selectors[i]);
            } catch (e) {
                continue;
            }
            if (!btn) {
                continue;
            }
            try {
                btn.dispatchEvent(new MouseEvent('click', {bubbles: true, cancelable: true}));
                log('back: click close ' + selectors[i]);
                return true;
            } catch (e2) {
            }
        }
        /* 文字是 × / ✕ / ✖ 的关闭按钮 */
        try {
            var nodes = viewer.querySelectorAll('div,span,i,button,a,svg');
            for (var k = 0; k < nodes.length && k < 400; k++) {
                var t = String(nodes[k].textContent || '').trim();
                if (t === '×' || t === '✕' || t === '✖') {
                    nodes[k].dispatchEvent(new MouseEvent('click', {bubbles: true, cancelable: true}));
                    log('back: click text close');
                    return true;
                }
            }
        } catch (e3) {
        }
        return false;
    }

    function closeSiteViewer(viewer) {
        var now = Date.now();
        var repeat = (viewer === lastViewer) && (now - lastViewerAt < 2000);
        lastViewer = viewer;
        lastViewerAt = now;
        if (!repeat && clickCloseControl(viewer)) {
            return true;
        }
        /* 再试 ESC 与点遮罩 */
        try {
            document.dispatchEvent(new KeyboardEvent('keydown',
                    {key: 'Escape', code: 'Escape', keyCode: 27, which: 27, bubbles: true}));
        } catch (e4) {
        }
        try {
            viewer.dispatchEvent(new MouseEvent('click', {bubbles: true, cancelable: true}));
        } catch (e5) {
        }
        if (!repeat) {
            log('back: site viewer esc/backdrop');
            return true;
        }
        /* 连按两次都没关掉 → 视觉隐藏，避免返回键空转 */
        try {
            viewer.style.setProperty('display', 'none', 'important');
            log('back: site viewer force-hidden');
        } catch (e6) {
        }
        return true;
    }

    /* 原生 onBackPressed 调这里：返回 true = 已经处理掉，不要再后退 */
    window.__bataredHandleBack = function () {
        try {
            if (document.getElementById('batared-media-viewer')
                    || document.getElementById('batared-fullscreen-video')) {
                if (typeof window.__bataredCloseMediaViewer === 'function') {
                    window.__bataredCloseMediaViewer();
                    log('back: closed batared overlay');
                    return true;
                }
            }
        } catch (e) {
        }
        try {
            var viewer = viewerAtPoint() || findSiteViewer();
            if (viewer) {
                return closeSiteViewer(viewer);
            }
        } catch (e2) {
        }
        return false;
    };

    /* ============ 持续维护：菜单重建后自动补回 ============ */

    try {
        var observer = new MutationObserver(function () {
            injectSettingsItem();
        });
        observer.observe(document.documentElement || document, {
            childList: true,
            subtree: true
        });
    } catch (e) {
    }

    /* 定时兜底：SPA 导航、主题切换等 observer 观察不到的场景 */
    setInterval(function () {
        injectSettingsItem();
    }, 600);

    injectSettingsItem();
})();
