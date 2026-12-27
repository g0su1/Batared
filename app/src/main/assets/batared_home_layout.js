/*
 * Batared 首页顶栏重构 (2.2.0)
 *
 * 效果：
 *   1. 顶栏（logo / 搜索 / 三条杠 / 频道标签栏）全部不渲染，信息流从屏幕最顶端开始。
 *   2. 搜索入口在原生底栏最左侧（MainActivity 的 SEARCH tab）。
 *   3. 首页只出「推荐」信息流，不需要切栏。
 *
 * 实现：
 *   - 只作用于首页（explore）。SPA 切到笔记/搜索/个人页会自动还原。
 *   - 所有样式挂在 <html>.batared-home-compact 下，随时可整体撤销。
 *   - r8：顶栏只保留频道标签栏。
 *   - r9：隐藏 header 之外残留的放大镜；频道栏递归拍平 + 实测对齐。
 *   - r10：砍掉整条频道标签栏（header 归零、频道栏 display:none）。
 *   - r11：header 改 display:none，并把页面到信息流整条链的 margin/padding-top 行内归零。
 *   - r12：上面两轮都没消掉顶部空档，说明空档不是这条链造成的。改成实测定位：
 *          · probeTop()  用 elementsFromPoint 在顶部几个点位取样，找出真正压在信息流
 *            上方的那一层（多半是站点另一个顶栏：position:fixed + 白底），如果是覆盖层
 *            就 display:none；含信息流内容的容器一律不动。
 *          · tightenTop() 量第一张卡片的上边界到屏幕顶的距离，如果还有空隙，就用
 *            margin-top 负值把信息流整体上提（带收敛判断：提了不动就撤回并放弃，
 *            避免无限上滑）。
 *          · 探测/修正结果写进 XhsNativeBridge.log，设置页「导出日志」能看到。
 *   - r13：去掉首页右侧两个悬浮入口——网页的刷新球（.reload，刷新改由「点底栏首页」触发）
 *          和发布/图片按钮（深色圆角方块那类，按「贴右 + fixed/absolute」实测判定）。
 *          刷新球只是 display:none，元素还在，顶部下滑刷新 / 底栏首页刷新照旧能点它。
 *   - r14：修 r10~r13 的连带伤害——笔记详情页被当成首页，整套首页规则（顶栏折叠、
 *          信息流链归零、tightenTop 的负 margin）全压在详情页上，结果详情图片被顶出屏幕、
 *          只剩评论。根因：isHome() 用的是 path.indexOf('/explore') === 0，而详情页 URL
 *          正是 /explore/{笔记id}。现在只认 / 和 /explore（含尾斜杠），详情页一律还原。
 *          离开首页时额外撤销 tightenTop 写下的 margin-top（它没走 remember() 那套）。
 *          进详情页时把残留滚动位置复位到顶部一次，避免继承信息流的 scrollY。
 *   - r15：从详情返回首页时回到「原来那张笔记」的位置，不再跳回顶部。
 *          根因：r14 为保证详情页图片可见，进详情时主动 scrollTo(0,0)，首页位置被丢弃。
 *          改法：点卡片那一刻（click 捕获阶段，早于站点 pushState）记下滚动量与
 *          「视口最上方那张卡（note id）」作为锚点；返回首页后按锚点还原，
 *          多轮校正 + 用户一滑动就立即放弃，不会把人拽回去。
 *   - r16：快照同步落原生 SharedPreferences。若 WebView history 为空被迫 loadUrl
 *          重新加载首页，页面内存里的快照会随页面销毁，改由原生读回后再还原；
 *          同时原生 performBack 对详情页不再直接退出 Activity 回桌面。
 */
(function () {
    var VERSION = '2.2.0-r16';
    if (window.__bataredHomeLayout === VERSION) {
        return;
    }
    window.__bataredHomeLayout = VERSION;

    var root = document.documentElement;
    var STYLE_ID = 'batared-home-layout-style';
    var HOOK = 'batared-home-compact';

    var logged = {};

    function log(msg) {
        if (logged[msg]) {
            return;
        }
        logged[msg] = 1;
        try {
            if (window.XhsNativeBridge && window.XhsNativeBridge.log) {
                window.XhsNativeBridge.log('[home-layout] ' + msg);
            }
        } catch (e) {
        }
    }

    var CSS = ''
            /* ============ 顶栏：整条去掉，信息流顶到屏幕最上 ============ */
            /* r12：之前按 `#global > .header-container:first-of-type` 这条路走，实际没命中
               （白底、56dp 高、fixed 在顶上的那层就是它），改成按类名收，不再猜层级 */
            + 'html.' + HOOK + ' header.mask-paper,'
            + 'html.' + HOOK + ' .header-container,'
            + 'html.' + HOOK + ' #global > .header-container:first-of-type{'
            + 'display:none!important;height:0!important;min-height:0!important;max-height:0!important;'
            + 'padding:0!important;margin:0!important;border:0!important;'
            + 'background:transparent!important;box-shadow:none!important;'
            + 'overflow:visible!important;'
            + 'position:static!important;top:auto!important;z-index:auto!important;}'
            + 'html.' + HOOK + ' header.mask-paper > *{display:none!important;}'

            /* ============ 频道标签栏整体隐藏 ============ */
            + 'html.' + HOOK + ' #channel-container,'
            + 'html.' + HOOK + ' .channel-container,'
            + 'html.' + HOOK + ' .channel-scroll-container,'
            + 'html.' + HOOK + ' .channel-top,'
            + 'html.' + HOOK + ' #channel-top{'
            + 'display:none!important;width:0!important;min-width:0!important;'
            + 'height:0!important;min-height:0!important;max-height:0!important;'
            + 'margin:0!important;padding:0!important;border:0!important;'
            + 'overflow:hidden!important;visibility:hidden!important;}'

            /* ============ 去掉小红书 logo ============ */
            + 'html.' + HOOK + ' a#link-guide,'
            + 'html.' + HOOK + ' a:has(>img.header-logo),'
            + 'html.' + HOOK + ' .header-logo-wrapper,'
            + 'html.' + HOOK + ' img.header-logo{'
            + 'display:none!important;width:0!important;min-width:0!important;'
            + 'max-width:0!important;height:0!important;overflow:hidden!important;margin:0!important;}'

            /* ============ 搜索 / 三条杠菜单 / 顶部残留放大镜 ============ */
            + 'html.' + HOOK + ' .search-layout,'
            + 'html.' + HOOK + ' .ai-header-input,'
            + 'html.' + HOOK + ' [class*="search-input-wrapper"],'
            + 'html.' + HOOK + ' .header-search-container,'
            + 'html.' + HOOK + ' #small-more-info,'
            + 'html.' + HOOK + ' .menu-icon-dropdown-nav{'
            + 'display:none!important;width:0!important;min-width:0!important;'
            + 'height:0!important;overflow:hidden!important;margin:0!important;padding:0!important;}'
            + 'html.' + HOOK + ' #search-btn,'
            + 'html.' + HOOK + ' #search-icon,'
            + 'html.' + HOOK + ' #search-entry,'
            + 'html.' + HOOK + ' .search-icon,'
            + 'html.' + HOOK + ' .icon-search,'
            + 'html.' + HOOK + ' .search-btn,'
            + 'html.' + HOOK + ' .search-entry,'
            + 'html.' + HOOK + ' .magnifier,'
            + 'html.' + HOOK + ' .magnifier-wrapper,'
            + 'html.' + HOOK + ' [class*="search-btn"],'
            + 'html.' + HOOK + ' [class*="searchBtn"],'
            + 'html.' + HOOK + ' [class*="search-icon"],'
            + 'html.' + HOOK + ' [class*="searchIcon"],'
            + 'html.' + HOOK + ' [class*="magnif"]{'
            + 'display:none!important;width:0!important;min-width:0!important;'
            + 'height:0!important;min-height:0!important;overflow:hidden!important;'
            + 'margin:0!important;padding:0!important;border:0!important;}'
            + 'html.' + HOOK + ' .header-container .pc-btn,'
            + 'html.' + HOOK + ' .menu > .pc-btn,'
            + 'html.' + HOOK + ' .menu > div > .channel-btn{display:none!important;}'

            /* ============ 信息流全屏 ============ */
            + 'html.' + HOOK + ' #global,'
            + 'html.' + HOOK + ' .main-container,'
            + 'html.' + HOOK + ' .main-content,'
            + 'html.' + HOOK + ' .feeds-page,'
            + 'html.' + HOOK + ' #exploreFeeds,'
            + 'html.' + HOOK + ' #mfContainer{'
            + 'width:100vw!important;max-width:100vw!important;'
            + 'margin-left:0!important;margin-right:0!important;box-sizing:border-box!important;}'
            + 'html.' + HOOK + ' .feeds-page,'
            + 'html.' + HOOK + ' #exploreFeeds{padding-top:0!important;margin-top:0!important;}'
            + 'html.' + HOOK + ' #exploreFeeds,'
            + 'html.' + HOOK + ' .feeds-page{padding-bottom:84px!important;}'

            /* ============ r13：首页右侧悬浮入口收掉（刷新球 / 发布按钮） ============ */
            + 'html.' + HOOK + ' .reload,'
            + 'html.' + HOOK + ' .reload-float,'
            + 'html.' + HOOK + ' #reload,'
            + 'html.' + HOOK + ' #publish-btn,'
            + 'html.' + HOOK + ' .publish-btn,'
            + 'html.' + HOOK + ' .publish-entry,'
            + 'html.' + HOOK + ' .create-note-entry,'
            + 'html.' + HOOK + ' .note-publish-btn{'
            + 'display:none!important;}';

    function ensureStyle() {
        var style = document.getElementById(STYLE_ID);
        if (!style) {
            style = document.createElement('style');
            style.id = STYLE_ID;
            (document.head || root).appendChild(style);
        }
        if (style.textContent !== CSS) {
            style.textContent = CSS;
        }
    }

    /* r14：只认信息流首页。笔记详情的 URL 是 /explore/{id}，用 indexOf('/explore')===0
       会把详情页也圈进来，整套首页规则压上去（顶栏折叠 + 信息流链归零 + 负 margin），
       于是详情图片被顶出屏幕、只剩评论。这里必须精确匹配。 */
    function isHome() {
        var path = String(location.pathname || '/');
        return path === '/' || path === '/explore' || path === '/explore/';
    }

    /* r14：笔记详情路径（Java 侧 isNotePageUrl 的同一套规则） */
    function isNoteDetail() {
        var path = String(location.pathname || '/');
        return /^\/explore\/[^/]+\/?$/.test(path)
                || /^\/discovery\/item\/(?:sgh\/)?[^/]+\/?$/.test(path)
                || /^\/red_video\/[^/]+\/?$/.test(path);
    }

    /* ---------------- 行内顶栏压制（站点主题注入会回写 height:36px 行内 !important） ---------------- */
    var touched = [];
    var TOP_CHAIN = '#global,.main-container,.main-content,.feeds-page,#exploreFeeds,#mfContainer';

    function remember(el, prop) {
        var store = el.__btTopOrig;
        if (!store) {
            store = el.__btTopOrig = {};
            touched.push(el);
        }
        if (!Object.prototype.hasOwnProperty.call(store, prop)) {
            store[prop] = el.style.getPropertyValue(prop);
        }
    }

    function zero(el, prop) {
        remember(el, prop);
        el.style.setProperty(prop, '0', 'important');
    }

    function flattenTop() {
        /* r12：按类名找顶栏（`#global > .header-container:first-of-type` 这条路径实际没命中） */
        var headers = document.querySelectorAll('header.mask-paper,.header-container');
        for (var i = 0; i < headers.length; i++) {
            var h = headers[i];
            remember(h, 'display');
            h.style.setProperty('display', 'none', 'important');
            zero(h, 'height');
            zero(h, 'min-height');
            zero(h, 'max-height');
            zero(h, 'padding');
            zero(h, 'margin');
            remember(h, 'position');
            h.style.setProperty('position', 'static', 'important');
            remember(h, 'top');
            h.style.setProperty('top', 'auto', 'important');
        }
        var chain = document.querySelectorAll(TOP_CHAIN);
        for (var k = 0; k < chain.length; k++) {
            zero(chain[k], 'margin-top');
            zero(chain[k], 'padding-top');
        }
    }

    function restoreTop() {
        for (var i = 0; i < touched.length; i++) {
            var el = touched[i];
            var store = el.__btTopOrig;
            if (!store) {
                continue;
            }
            for (var key in store) {
                if (!Object.prototype.hasOwnProperty.call(store, key)) {
                    continue;
                }
                if (store[key]) {
                    el.style.setProperty(key, String(store[key]).replace(/\s*!important\s*$/i, ''), '');
                } else {
                    el.style.removeProperty(key);
                }
            }
            el.__btTopOrig = null;
        }
        touched.length = 0;
    }

    /* r14：首页上按选择器/几何位置临时隐藏的节点（放大镜、发布入口等）也要能还原，
       否则它们的 display:none 会跟着带到详情页，把详情页上同类元素一起盖掉。 */
    var softHidden = [];

    function softHide(el) {
        if (!el || el.__btSoftHidden !== undefined) {
            return;
        }
        el.__btSoftHidden = el.style.getPropertyValue('display');
        el.style.setProperty('display', 'none', 'important');
        softHidden.push(el);
    }

    function restoreSoftHidden() {
        for (var i = 0; i < softHidden.length; i++) {
            var el = softHidden[i];
            if (!el) {
                continue;
            }
            if (el.__btSoftHidden) {
                el.style.setProperty('display', el.__btSoftHidden, '');
            } else {
                el.style.removeProperty('display');
            }
            el.__btSoftHidden = undefined;
        }
        softHidden.length = 0;
    }

    /* ---------------- 顶部放大镜兜底 ---------------- */
    var SEARCHISH = /search|magnif|搜索/i;

    function hideStrayTopSearch() {
        var nodes;
        try {
            nodes = document.querySelectorAll(
                    '[class*="search"],[class*="Search"],[id*="search"],[id*="magnif"],'
                    + '[class*="magnif"],[aria-label*="搜索"],[title*="搜索"]');
        } catch (e) {
            return;
        }
        for (var i = 0; i < nodes.length; i++) {
            var el = nodes[i];
            if (!el || el.nodeType !== 1) {
                continue;
            }
            if (el.closest('#exploreFeeds,.feeds-page')) {
                continue;
            }
            var key = String(el.className || '') + ' ' + String(el.id || '') + ' '
                    + String(el.getAttribute('aria-label') || '') + ' '
                    + String(el.getAttribute('title') || '');
            if (!SEARCHISH.test(key)) {
                continue;
            }
            var rect;
            try {
                rect = el.getBoundingClientRect();
            } catch (e2) {
                continue;
            }
            if (!rect || rect.width < 4 || rect.height < 4) {
                continue;
            }
            if (rect.top > 180 || rect.bottom < -20) {
                continue;
            }
            softHide(el);
        }
    }

    /* ---------------- 信息流第一张卡片（量顶部空档用） ---------------- */
    var ITEM_SELECTOR = '#exploreFeeds .note-item,#exploreFeeds [data-index],'
            + '#mfContainer .note-item,.feeds-container .note-item,'
            + '#exploreFeeds section,#exploreFeeds > div > div,#mfContainer > div > div';

    function firstFeedItem() {
        var best = null;
        var nodes;
        try {
            nodes = document.querySelectorAll(ITEM_SELECTOR);
        } catch (e) {
            return null;
        }
        for (var i = 0; i < nodes.length; i++) {
            var el = nodes[i];
            var r;
            try {
                r = el.getBoundingClientRect();
            } catch (e2) {
                continue;
            }
            if (!r || r.width < 80 || r.height < 60) {
                continue;
            }
            if (!best || r.top < best.top) {
                best = {el: el, top: r.top, width: r.width};
            }
        }
        return best;
    }

    function feedRoot() {
        var node = document.querySelector('#exploreFeeds');
        if (!node) {
            node = document.querySelector('.feeds-page');
        }
        if (!node) {
            node = document.querySelector('#mfContainer');
        }
        return node;
    }

    /* ---------------- r12：找出压在顶部的覆盖层 ---------------- */
    function culpritAt(x, y, item, w) {
        var stack;
        try {
            stack = document.elementsFromPoint ? document.elementsFromPoint(x, y)
                    : [document.elementFromPoint(x, y)];
        } catch (e) {
            return null;
        }
        if (!stack) {
            return null;
        }
        for (var i = 0; i < stack.length; i++) {
            var el = stack[i];
            if (!el || el.nodeType !== 1) {
                continue;
            }
            var tag = String(el.tagName || '').toLowerCase();
            if (tag === 'html' || tag === 'body') {
                continue;
            }
            /* 信息流自身（及其容器）绝不动 */
            if (el.id === 'global' || el.id === 'exploreFeeds' || el.id === 'mfContainer') {
                continue;
            }
            if (el.closest && el.closest('#exploreFeeds,.feeds-page,.feeds-container,#mfContainer')) {
                continue;
            }
            var feed = feedRoot();
            if (feed && el.contains && el.contains(feed)) {
                continue;
            }
            if (item && (el === item || (el.contains && el.contains(item)))) {
                continue;
            }
            var r;
            try {
                r = el.getBoundingClientRect();
            } catch (e2) {
                continue;
            }
            if (!r || r.width < w * 0.5 || r.height < 8) {
                continue;
            }
            /* 整屏高度的容器（#app 之类）不是顶栏，别误杀 */
            if (r.height > (window.innerHeight || 640) * 0.6) {
                continue;
            }
            var cs;
            try {
                cs = window.getComputedStyle(el);
            } catch (e3) {
                continue;
            }
            var bg = String(cs.backgroundColor || '');
            var opaque = bg && bg !== 'transparent'
                    && !/rgba\(\s*0,\s*0,\s*0,\s*0\s*\)/.test(bg);
            if (!opaque && String(cs.backgroundImage || 'none') === 'none') {
                continue;
            }
            return el;
        }
        return null;
    }

    function probeTop(item) {
        if (!item) {
            return null;
        }
        var w = window.innerWidth || 360;
        var points = [[w * 0.5, 6], [w * 0.5, 20], [w * 0.18, 36], [w * 0.82, 52]];
        for (var i = 0; i < points.length; i++) {
            var el = culpritAt(points[i][0], points[i][1], item.el, w);
            if (el) {
                return el;
            }
        }
        return null;
    }

    function killTopCover(item) {
        var el = probeTop(item);
        if (!el) {
            return false;
        }
        var desc = (el.tagName || '?') + '#' + (el.id || '') + '.' + String(el.className || '');
        log('top cover hidden: ' + desc.slice(0, 120));
        remember(el, 'display');
        el.style.setProperty('display', 'none', 'important');
        zero(el, 'height');
        zero(el, 'min-height');
        zero(el, 'max-height');
        return true;
    }

    /* ---------------- r12：仍有空隙则把信息流整体上提（带收敛保护） ---------------- */
    function tightenTop(item) {
        var feed = feedRoot();
        if (!feed || !item || feed.__btGiveUp) {
            return;
        }
        if ((window.scrollY || window.pageYOffset || 0) > 2) {
            return;
        }
        var gap = Math.round(item.top);
        /* 以 DOM 上真实的行内 margin-top 为准（站点重渲染会把它抹掉） */
        var shift = parseFloat(feed.style.getPropertyValue('margin-top')) || 0;
        feed.__btShift = shift;
        if (shift !== 0 && typeof feed.__btGapAtShift === 'number'
                && Math.abs(gap - feed.__btGapAtShift) <= 2) {
            /* 上提没有让卡片跟着动 → 不是布局空隙，撤回并放弃，避免无限上滑 */
            if (feed.__btMarginOrig) {
                feed.style.setProperty('margin-top', feed.__btMarginOrig, 'important');
            } else {
                feed.style.removeProperty('margin-top');
            }
            feed.__btShift = 0;
            feed.__btGiveUp = true;
            log('tighten gave up, gap=' + gap);
            return;
        }
        if (Math.abs(gap) <= 2) {
            return;
        }
        if (typeof feed.__btMarginOrig !== 'string') {
            feed.__btMarginOrig = feed.style.getPropertyValue('margin-top');
        }
        var next = shift - gap;
        if (next < -160) {
            next = -160;
        }
        if (next > 160) {
            next = 160;
        }
        feed.style.setProperty('margin-top', next + 'px', 'important');
        feed.__btShift = next;
        feed.__btGapAtShift = gap;
        log('tighten gap ' + gap + ' -> ' + next);
    }

    /* ---------------- 默认「推荐」 ---------------- */
    var ACTIVE_RE = /active|selected|current|checked/i;

    function isChannelActive(el) {
        if (!el) {
            return false;
        }
        if (ACTIVE_RE.test(String(el.className || ''))) {
            return true;
        }
        var marks = el.querySelectorAll('[class]');
        for (var i = 0; i < marks.length; i++) {
            if (ACTIVE_RE.test(String(marks[i].className || ''))) {
                return true;
            }
        }
        return false;
    }

    function ensureDefaultChannel() {
        if (window.__btChannelPicked) {
            return;
        }
        var bar = document.getElementById('channel-container')
                || document.querySelector('.channel-scroll-container');
        if (!bar) {
            return;
        }
        var items = bar.querySelectorAll('.channel');
        if (items.length < 2) {
            return;
        }
        if (isChannelActive(items[0])) {
            window.__btChannelPicked = true;
            return;
        }
        for (var i = 1; i < items.length; i++) {
            if (isChannelActive(items[i])) {
                window.__btChannelPicked = true;
                try {
                    items[0].click();
                } catch (e) {
                }
                return;
            }
        }
    }

    /* r13：首页右侧的悬浮入口（刷新球 / 发布按钮）——站点类名不好猜，
       这里按「fixed/absolute + 贴右半边 + 不在信息流内」实测判定后隐藏。 */
    var FLOAT_HINT = /publish|reload|create-note|createNote|post-btn|postBtn/i;

    function hideFloatingRightButtons() {
        var nodes;
        try {
            nodes = document.querySelectorAll(
                    '[class*="publish"],[class*="Publish"],[class*="reload"],'
                    + '[class*="createNote"],[class*="create-note"],[id*="publish"],[id*="reload"]');
        } catch (e) {
            return;
        }
        var w = window.innerWidth || 360;
        for (var i = 0; i < nodes.length; i++) {
            var el = nodes[i];
            if (!el || el.nodeType !== 1) {
                continue;
            }
            if (el.closest && el.closest('#exploreFeeds,.feeds-page,.feeds-container,#mfContainer')) {
                continue;
            }
            var key = String(el.className || '') + ' ' + String(el.id || '');
            if (!FLOAT_HINT.test(key)) {
                continue;
            }
            var cs;
            try {
                cs = window.getComputedStyle(el);
            } catch (e2) {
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
            if (!r || r.width < 12 || r.height < 12) {
                continue;
            }
            /* 只收贴右边的悬浮入口（左侧的发布入口留给站点自己） */
            if (r.left < w * 0.55) {
                continue;
            }
            softHide(el);
        }
        hideRightFloatingIcons();
    }

    /* r13 第二轮：不靠类名的几何判定。悬浮入口一般挂在根节点附近（不会塞进信息流里），
       所以只扫 #global / body 的直接与次一级子节点：贴右边、尺寸不大、带图标的那类块。 */
    var FLOAT_SKIP = /player|video|audio|live|danmu|mini|window|mask|curtain|overlay/i;

    function hideRightFloatingIcons() {
        var nodes;
        try {
            nodes = document.querySelectorAll('#global > *, body > *, #global > * > *');
        } catch (e) {
            return;
        }
        var w = window.innerWidth || 360;
        var h = window.innerHeight || 640;
        for (var i = 0; i < nodes.length; i++) {
            var el = nodes[i];
            if (!el || el.nodeType !== 1) {
                continue;
            }
            if (el.closest && el.closest('#exploreFeeds,.feeds-page,.feeds-container,#mfContainer')) {
                continue;
            }
            var key = String(el.className || '') + ' ' + String(el.id || '');
            if (FLOAT_SKIP.test(key)) {
                continue;
            }
            var r;
            try {
                r = el.getBoundingClientRect();
            } catch (e2) {
                continue;
            }
            if (!r || r.width < 16 || r.height < 16) {
                continue;
            }
            /* 只要贴右下角、单个图标大小的悬浮块 */
            if (r.width > 96 || r.height > 96) {
                continue;
            }
            if (r.left < w * 0.6 || r.top < h * 0.35) {
                continue;
            }
            var cs;
            try {
                cs = window.getComputedStyle(el);
            } catch (e3) {
                continue;
            }
            if (cs.position !== 'fixed' && cs.position !== 'absolute') {
                continue;
            }
            /* 带图标（svg / img / 背景图）才算悬浮按钮，纯色块可能是装饰 */
            var hasIcon = !!(el.querySelector && el.querySelector('svg,img,i'));
            if (!hasIcon && String(cs.backgroundImage || 'none') === 'none') {
                continue;
            }
            softHide(el);
        }
    }

    /* r14：tightenTop 的 margin-top 没走 remember() 那套，这里单独撤回 */
    function restoreFeedShift() {
        var feed = feedRoot();
        if (!feed) {
            return;
        }
        if (typeof feed.__btMarginOrig === 'string') {
            if (feed.__btMarginOrig) {
                feed.style.setProperty('margin-top', feed.__btMarginOrig, 'important');
            } else {
                feed.style.removeProperty('margin-top');
            }
        }
        feed.__btShift = 0;
        feed.__btGapAtShift = null;
        feed.__btGiveUp = false;
        feed.__btMarginOrig = null;
    }

    /* r14：从信息流点进笔记时，SPA 复用同一个滚动容器，scrollY 会被带过去，
       详情页一进来就停在评论那一段、图片在屏幕外。进详情时复位一次。 */
    function resetScrollForDetail() {
        /* r15：定时器可能晚于路由切回首页才执行，先把首页的位置拨回顶部就坏了 */
        if (!isNoteDetail()) {
            return;
        }
        try {
            window.scrollTo(0, 0);
        } catch (e) {
        }
        try {
            var se = document.scrollingElement || document.documentElement;
            if (se && se.scrollTop) {
                se.scrollTop = 0;
            }
        } catch (e) {
        }
        try {
            var node = document.querySelector('.note-container,.note-detail,.media-container');
            while (node && node !== document.body && node !== root) {
                if (node.scrollTop) {
                    node.scrollTop = 0;
                }
                node = node.parentElement;
            }
        } catch (e) {
        }
    }

    /* ============ r15：首页滚动位置快照 / 还原 ============
       进详情时我们必须把滚动拨到 0（否则图片在屏幕外、只剩评论），这就把首页位置丢了。
       所以改为「离开前记下来、回来后放回去」。不直接用 scrollTop，因为返回前后
       内容高度会变（header 重新折叠、图片懒加载），按锚点卡片重算才准。 */

    var homeScrollSnap = null;
    var restoringScroll = false;

    function scrollerOf() {
        var se = document.scrollingElement || document.documentElement;
        if (se && se.scrollHeight > se.clientHeight + 8) {
            return {el: se, win: true};
        }
        var list = ['#exploreFeeds', '.feeds-page', '#mfContainer'];
        for (var i = 0; i < list.length; i++) {
            var n = document.querySelector(list[i]);
            if (!n || n.scrollHeight <= n.clientHeight + 8) {
                continue;
            }
            var oy = '';
            try {
                oy = String(window.getComputedStyle(n).overflowY || '');
            } catch (e) {
            }
            if (oy === 'auto' || oy === 'scroll') {
                return {el: n, win: false};
            }
        }
        return se ? {el: se, win: true} : null;
    }

    function scrollTopOf(s) {
        if (!s) {
            return 0;
        }
        if (s.win) {
            /* 不能用 `scrollTop || pageYOffset`：scrollTop 为 0 时会把另一边的旧值取过来，
               两处不一致就会误判「站点已恢复」。取两者较大值。 */
            var a = s.el.scrollTop || 0;
            var b = window.pageYOffset || 0;
            return Math.max(0, Math.round(a > b ? a : b));
        }
        return Math.max(0, Math.round(s.el.scrollTop || 0));
    }

    function setScrollTopOf(s, v) {
        if (!s) {
            return;
        }
        v = Math.max(0, Math.round(v));
        if (s.win) {
            try {
                window.scrollTo(0, v);
            } catch (e) {
            }
            try {
                s.el.scrollTop = v;
            } catch (e2) {
            }
        } else {
            try {
                s.el.scrollTop = v;
            } catch (e3) {
            }
        }
    }

    /* 卡片 → 稳定标识（note id 优先，退化到 data-index） */
    function itemKey(el) {
        if (!el) {
            return null;
        }
        var a = null;
        try {
            a = el.querySelector('a[href*="/explore/"],a[href*="/discovery/item/"],'
                    + 'a[href*="/red_video/"]');
        } catch (e) {
        }
        if (!a && el.getAttribute && el.getAttribute('href')) {
            a = el;
        }
        var href = a && a.getAttribute ? a.getAttribute('href') : null;
        if (href) {
            var m = /(?:explore|discovery\/item|red_video)\/([0-9a-zA-Z_-]+)/.exec(href);
            if (m) {
                return m[1];
            }
            return href;
        }
        var idx = el.getAttribute ? el.getAttribute('data-index') : null;
        return idx != null ? 'idx:' + idx : null;
    }

    /* 视口内最上方那张卡（跨过顶部边界的算最上），连带它的 top 偏移 */
    function anchorItem() {
        var nodes;
        try {
            nodes = document.querySelectorAll(ITEM_SELECTOR);
        } catch (e) {
            return null;
        }
        var vh = window.innerHeight || 640;
        var best = null;
        for (var i = 0; i < nodes.length; i++) {
            var el = nodes[i];
            var r;
            try {
                r = el.getBoundingClientRect();
            } catch (e2) {
                continue;
            }
            if (!r || r.width < 80 || r.height < 60) {
                continue;
            }
            if (r.bottom <= 2 || r.top >= vh) {
                continue;
            }
            var key = itemKey(el);
            if (!key) {
                continue;
            }
            if (!best || r.top < best.top) {
                best = {key: key, top: Math.round(r.top)};
            }
        }
        return best;
    }

    function findItemByKey(key) {
        var nodes;
        try {
            nodes = document.querySelectorAll(ITEM_SELECTOR);
        } catch (e) {
            return null;
        }
        for (var i = 0; i < nodes.length; i++) {
            if (itemKey(nodes[i]) === key) {
                return nodes[i];
            }
        }
        return null;
    }

    /* force=false 时，3 秒内已有的快照不覆盖（点卡片记下的那份比路由变化时更准） */
    function snapshotScroll(force) {
        var now = Date.now();
        if (!force && homeScrollSnap && now - homeScrollSnap.at < 3000) {
            return;
        }
        var s = scrollerOf();
        if (!s) {
            return;
        }
        var a = anchorItem();
        homeScrollSnap = {
            top: scrollTopOf(s),
            key: a ? a.key : null,
            offset: a ? a.top : 0,
            at: now
        };
        /* r16：同步落原生，供「history 为空 → loadUrl 重载首页」时读回 */
        try {
            var bridge = window.XhsNativeBridge;
            if (bridge && typeof bridge.saveHomeScroll === 'function') {
                bridge.saveHomeScroll(homeScrollSnap.top, homeScrollSnap.key || '',
                        homeScrollSnap.offset);
            }
        } catch (e) {
        }
    }

    function saveHomeScroll() {
        if (!isHome()) {
            return;
        }
        snapshotScroll(false);
    }

    /* 返回首页后还原：多轮校正，用户一动手就放弃（不抢手势） */
    function restoreHomeScroll() {
        var snap = homeScrollSnap;
        if (!snap || restoringScroll) {
            return;
        }
        restoringScroll = true;
        var cancelled = false;
        var tries = 0;
        var deadline = Date.now() + 1600;

        var stop = function (ev) {
            if (ev && ev.isTrusted === false) {
                return;
            }
            cancelled = true;
        };
        var evts = ['touchstart', 'touchmove', 'mousedown', 'wheel', 'keydown'];
        for (var i = 0; i < evts.length; i++) {
            try {
                window.addEventListener(evts[i], stop, {passive: true, once: true});
            } catch (e) {
                window.addEventListener(evts[i], stop);
            }
        }
        var cleanup = function () {
            for (var i = 0; i < evts.length; i++) {
                try {
                    window.removeEventListener(evts[i], stop);
                } catch (e) {
                }
            }
        };
        var finish = function () {
            cleanup();
            restoringScroll = false;
            homeScrollSnap = null;
            try {
                var bridge = window.XhsNativeBridge;
                if (bridge && typeof bridge.clearHomeScroll === 'function') {
                    bridge.clearHomeScroll();
                }
            } catch (e) {
            }
        };

        var lastSet = null;

        var tick = function () {
            if (cancelled) {
                finish();
                return;
            }
            var s = scrollerOf();
            if (!s) {
                finish();
                return;
            }
            tries++;
            /* 自检：上一拍是我们写的值，这一拍却变了 —— 说明站点或用户动了滚动，不再干预。
               （touchstart 之类的事件监听只是辅助，手势可能走别的路径，这里兜住） */
            var cur0 = scrollTopOf(s);
            if (lastSet !== null && Math.abs(cur0 - lastSet) > 4) {
                finish();
                return;
            }
            /* 站点自己已经把位置放回去了，就别再碰 */
            if (tries === 1 && Math.abs(cur0 - snap.top) <= 4) {
                finish();
                return;
            }
            var ok = false;
            if (snap.key) {
                var target = findItemByKey(snap.key);
                if (target) {
                    var r = target.getBoundingClientRect();
                    setScrollTopOf(s, scrollTopOf(s) + (r.top - snap.offset));
                    var r2 = target.getBoundingClientRect();
                    ok = Math.abs(r2.top - snap.offset) <= 2;
                }
            }
            if (!ok) {
                /* 锚点还没渲染出来（列表重建 / 懒加载中），先按原 scrollTop 落位，
                   内容不够高时浏览器自己截到最大值，下一轮再校 */
                setScrollTopOf(s, snap.top);
            }
            lastSet = scrollTopOf(s);
            if ((ok && tries >= 2) || tries >= 8 || Date.now() > deadline) {
                finish();
                return;
            }
            setTimeout(tick, 130);
        };
        setTimeout(tick, 0);
    }

    var lastPath = String(location.pathname || '/');

    function apply() {
        var path = String(location.pathname || '/');
        if (path !== lastPath) {
            var prev = lastPath;
            var cameFromHome = prev === '/' || prev === '/explore' || prev === '/explore/';
            var cameFromInner = !cameFromHome && prev !== path;
            lastPath = path;
            if (isNoteDetail()) {
                if (cameFromHome) {
                    /* 兜底：卡片不是 <a> 而是 JS 导航时，click 捕获里没记到，这里补一次 */
                    snapshotScroll(false);
                }
                setTimeout(resetScrollForDetail, 0);
                setTimeout(resetScrollForDetail, 120);
            } else if (isHome() && cameFromInner) {
                /* 从详情（或用户主页）回到首页：放回原位置 */
                restoreHomeScroll();
            }
        }
        if (!isHome()) {
            if (root.classList.contains(HOOK)) {
                root.classList.remove(HOOK);
                try {
                    restoreTop();
                } catch (e) {
                }
            }
            try {
                restoreFeedShift();
            } catch (e) {
            }
            try {
                restoreSoftHidden();
            } catch (e) {
            }
            return;
        }
        ensureStyle();
        if (!root.classList.contains(HOOK)) {
            root.classList.add(HOOK);
        }
        try {
            flattenTop();
        } catch (e) {
        }
        try {
            hideStrayTopSearch();
        } catch (e) {
        }
        try {
            hideFloatingRightButtons();
        } catch (e) {
        }
        var item = null;
        try {
            item = firstFeedItem();
            /* 覆盖层被摘掉后布局会变，必须重新量一次再决定要不要上提 */
            if (killTopCover(item)) {
                item = firstFeedItem();
            }
            if (item) {
                tightenTop(item);
            }
        } catch (e) {
        }
        try {
            ensureDefaultChannel();
        } catch (e) {
        }
    }

    /* r16：页面刚加载完时，若内存里没有快照，从原生读回上次保存的首页位置。
       SPA 返回不会走这里（页面没销毁，homeScrollSnap 还在内存里）。 */
    function loadPersistedSnap() {
        if (homeScrollSnap || !isHome()) {
            return;
        }
        try {
            var bridge = window.XhsNativeBridge;
            if (!bridge || typeof bridge.getHomeScroll !== 'function') {
                return;
            }
            var raw = bridge.getHomeScroll();
            if (!raw || typeof raw !== 'string') {
                return;
            }
            var parts = raw.split(',');
            if (parts.length < 3) {
                return;
            }
            var top = parseFloat(parts[0]);
            var offset = parseFloat(parts[2]);
            if (!isFinite(top) || top < 0) {
                return;
            }
            homeScrollSnap = {
                top: top,
                key: parts[1] || null,
                offset: isFinite(offset) ? offset : 0,
                at: Date.now()
            };
            setTimeout(restoreHomeScroll, 80);
        } catch (e) {
        }
    }

    try {
        apply();
    } catch (e) {
    }
    try {
        loadPersistedSnap();
    } catch (e) {
    }

    /* SPA 走 pushState，没有 onPageFinished；钩路由 + DOM 观察兜底 */
    try {
        if (!window.__btHomeRouteHooked) {
            window.__btHomeRouteHooked = true;
            var notify = function () {
                try {
                    apply();
                } catch (e) {
                }
            };
            ['pushState', 'replaceState'].forEach(function (name) {
                var original = history[name];
                if (typeof original === 'function' && !original.__btHomeWrapped) {
                    var wrapped = function () {
                        var result = original.apply(this, arguments);
                        setTimeout(notify, 0);
                        return result;
                    };
                    wrapped.__btHomeWrapped = true;
                    history[name] = wrapped;
                }
            });
            window.addEventListener('popstate', notify);
            window.addEventListener('hashchange', notify);
        }
    } catch (e) {
    }

    /* r15：点卡片那一刻就记下首页滚动位置——捕获阶段执行，早于站点的 pushState/渲染，
       否则等路由变了再读，scrollTop 可能已经被详情页改过。 */
    try {
        if (!window.__btScrollHooked) {
            window.__btScrollHooked = true;
            document.addEventListener('click', function (ev) {
                try {
                    if (!isHome()) {
                        return;
                    }
                    var t = ev.target;
                    if (!t || !t.closest) {
                        return;
                    }
                    var a = t.closest('a[href*="/explore/"],a[href*="/discovery/item/"],'
                            + 'a[href*="/red_video/"]');
                    if (!a) {
                        return;
                    }
                    saveHomeScroll();
                } catch (e) {
                }
            }, true);
        }
    } catch (e) {
    }

    var pending = false;
    try {
        new MutationObserver(function () {
            if (pending) {
                return;
            }
            pending = true;
            setTimeout(function () {
                pending = false;
                try {
                    apply();
                } catch (e) {
                }
            }, 120);
        }).observe(document.documentElement || document, {childList: true, subtree: true});
    } catch (e) {
    }

    setInterval(function () {
        try {
            apply();
        } catch (e) {
        }
    }, 1000);
})();
