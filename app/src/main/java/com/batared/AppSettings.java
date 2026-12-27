            package com.batared;

            import android.content.Context;
            import android.content.SharedPreferences;
            
            /* JADX INFO: loaded from: classes.dex */
/* 14 */    public final class AppSettings {
                public static final String KEY_FLOATING_BALL_DRAGGABLE = "floating_ball_draggable_v1";
                public static final String KEY_FLOATING_BALL_ENABLED = "floating_ball_enabled_v1";
                public static final String KEY_HIDE_BOTTOM_BAR_ON_SCROLL = "hide_bottom_bar_on_scroll_v1";
            public static final String KEY_BOTTOM_BAR_CONFIG = "bottom_bar_config_v1";
            public static final String KEY_UPDATE_PROMPT_DISABLED = "update_prompt_disabled_v1";
            /* 2.0.6：记录「跳过此版本」跳过的那一版，只对这一个版本静音 */
            public static final String KEY_SKIPPED_UPDATE_VERSION = "update_skipped_version_v1";
            /* 2.0.7：老全局布尔的一次性迁移标记 */
            public static final String KEY_UPDATE_PROMPT_MIGRATED = "update_prompt_migrated_v2";
            public static final String KEY_TOP_LOGO_MODE = "top_logo_mode_v1";
            /* 顶部品牌位：0 Batared 字标（默认）/ 1 官方 logo 跟随主题色 / 2 官方 logo 原色 */
            public static final int LOGO_MODE_WORDMARK = 0;
            public static final int LOGO_MODE_OFFICIAL_TINT = 1;
            public static final int LOGO_MODE_OFFICIAL_ORIGINAL = 2;
            public static final String TAB_LIVE = "LIVE";
            public static final String TAB_PUBLISH = "PUBLISH";
            public static final String TAB_MESSAGES = "MESSAGES";
            public static final String DEFAULT_BOTTOM_BAR_CONFIG = "LIVE:1,PUBLISH:1,MESSAGES:1";
            private static final String[] BOTTOM_BAR_TAB_KEYS = {TAB_LIVE, TAB_PUBLISH, TAB_MESSAGES};
                public static final String KEY_IMMERSIVE_BROWSING = "immersive_browsing_enabled_v1";
                public static final String KEY_SETTINGS_BALL_DRAGGABLE = "settings_ball_draggable_v1";
                public static final String KEY_SETTINGS_BALL_ENABLED = "settings_ball_enabled_v1";
                /* 2.0.9：点悬浮球 / 下载成功失败时的触感反馈，默认开 */
                public static final String KEY_HAPTIC_FEEDBACK = "haptic_feedback_v1";
                /* 2.0.17：消息页通知悬浮球独立开关，不再跟随其它悬浮球 */
                public static final String KEY_NOTIFICATION_BALL_ENABLED = "notification_ball_enabled_v1";
                /* 2.3.1：首页单手握持跟随刷新悬浮球（默认开，与 PiliPlusPlus 行为一致） */
                public static final String KEY_GRIP_REFRESH_BALL_ENABLED = "grip_refresh_ball_enabled_v1";
                /* 2.0.17：原生主题——不注入自绘壳 UI、不做主题色修饰，直接用官方网页外观 */
                public static final String KEY_NATIVE_THEME = "native_theme_v1";
                /* 2.1.7：长按设置球打开什么。默认笔记工具，也可改成多账号 */
                public static final String KEY_BALL_LONG_PRESS = "settings_ball_long_press_v1";
                public static final int BALL_LONG_ACCOUNTS = 0;
                public static final int BALL_LONG_TOOLKIT = 1;
                public static final String PREFS_NAME = "batared_prefs";
                /* 2.2.0：三个悬浮球拖动后的绝对位置（相对 contentHost 左上） */
                private static final String KEY_BALL_POS_VIDEO = "ball_pos_video_v1";
                private static final String KEY_BALL_POS_SETTINGS = "ball_pos_settings_v1";
                private static final String KEY_BALL_POS_NOTIFICATION = "ball_pos_notification_v1";

/* 15 */        private AppSettings() {
                }

/* 19 */        public static boolean isFloatingBallEnabled(Context context) {
/* 20 */            return preferences(context).getBoolean(KEY_FLOATING_BALL_ENABLED, false);
                }

/* 23 */        public static void setFloatingBallEnabled(Context context, boolean z) {
/* 26 */            preferences(context).edit().putBoolean(KEY_FLOATING_BALL_ENABLED, z).apply();
                }

/* 29 */        public static boolean isFloatingBallDraggable(Context context) {
/* 30 */            return preferences(context).getBoolean(KEY_FLOATING_BALL_DRAGGABLE, true);
                }

/* 33 */        public static void setFloatingBallDraggable(Context context, boolean z) {
/* 36 */            preferences(context).edit().putBoolean(KEY_FLOATING_BALL_DRAGGABLE, z).apply();
                }

/* 2.0.9 */     public static boolean isHapticFeedbackEnabled(Context context) {
                    return preferences(context).getBoolean(KEY_HAPTIC_FEEDBACK, true);
                }

/* 2.0.9 */     public static void setHapticFeedbackEnabled(Context context, boolean z) {
                    preferences(context).edit().putBoolean(KEY_HAPTIC_FEEDBACK, z).apply();
                }

                /* 2.0.17：通知悬浮球独立开关，默认显示；与下载球 / 设置球互不影响 */
                public static boolean isNotificationBallEnabled(Context context) {
                    return preferences(context).getBoolean(KEY_NOTIFICATION_BALL_ENABLED, true);
                }

                public static void setNotificationBallEnabled(Context context, boolean z) {
                    preferences(context).edit().putBoolean(KEY_NOTIFICATION_BALL_ENABLED, z).apply();
                }

                /* 2.3.1：首页握姿刷新悬浮球，默认开启 */
                public static boolean isGripRefreshBallEnabled(Context context) {
                    return preferences(context).getBoolean(KEY_GRIP_REFRESH_BALL_ENABLED, true);
                }

                public static void setGripRefreshBallEnabled(Context context, boolean z) {
                    preferences(context).edit().putBoolean(KEY_GRIP_REFRESH_BALL_ENABLED, z).apply();
                }

                /* 2.0.17：原生主题，默认关闭（关闭=保留现有的自绘壳 UI 与主题色） */
                public static boolean isNativeThemeEnabled(Context context) {
                    return preferences(context).getBoolean(KEY_NATIVE_THEME, false);
                }

                public static void setNativeThemeEnabled(Context context, boolean z) {
                    preferences(context).edit().putBoolean(KEY_NATIVE_THEME, z).apply();
                }

                /* 系统当前是不是深色 */
                public static boolean isSystemNight(Context context) {
                    if (context == null) {
                        return false;
                    }
                    return (context.getResources().getConfiguration().uiMode
                            & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                            == android.content.res.Configuration.UI_MODE_NIGHT_YES;
                }

                /* 2.1.8：深浅色没有手动选项，主界面跟网页主题走（网页 onThemeChanged 驱动）。
                   这里保留系统深浅色作为「主界面还没起来」时的兜底值。 */
                public static boolean isNightMode(Context context) {
                    return isSystemNight(context);
                }

                public static int getBallLongPressAction(Context context) {
                    int action = preferences(context).getInt(KEY_BALL_LONG_PRESS, BALL_LONG_TOOLKIT);
                    return (action != BALL_LONG_ACCOUNTS && action != BALL_LONG_TOOLKIT)
                            ? BALL_LONG_TOOLKIT : action;
                }

                public static void setBallLongPressAction(Context context, int action) {
                    preferences(context).edit().putInt(KEY_BALL_LONG_PRESS,
                            (action == BALL_LONG_ACCOUNTS || action == BALL_LONG_TOOLKIT)
                                    ? action : BALL_LONG_TOOLKIT).apply();
                }

/* 39 */        /* 2.2.0：设置入口移到网页右上角菜单，悬浮球默认关闭；设置里仍可手动打开 */
        public static boolean isSettingsBallEnabled(Context context) {
/* 40 */            return preferences(context).getBoolean(KEY_SETTINGS_BALL_ENABLED, false);
                }

/* 43 */        public static void setSettingsBallEnabled(Context context, boolean z) {
/* 46 */            preferences(context).edit().putBoolean(KEY_SETTINGS_BALL_ENABLED, z).apply();
                }

/* 49 */        public static boolean isSettingsBallDraggable(Context context) {
/* 50 */            return preferences(context).getBoolean(KEY_SETTINGS_BALL_DRAGGABLE, true);
                }

/* 53 */        public static void setSettingsBallDraggable(Context context, boolean z) {
/* 56 */            preferences(context).edit().putBoolean(KEY_SETTINGS_BALL_DRAGGABLE, z).apply();
                }

                /* 2.2.0：悬浮球拖动位置。x/y 为相对 contentHost 的 left/top（px）。
                   hasX 为 false 表示从未保存过，调用方应回落到默认右下角位置。 */
                public static int[] getBallPosition(Context context, String ball) {
                    String key = ballPositionKey(ball);
                    if (key == null) {
                        return null;
                    }
                    String raw = preferences(context).getString(key, "");
                    if (raw == null || raw.length() == 0) {
                        return null;
                    }
                    try {
                        String[] parts = raw.split(",");
                        if (parts.length == 2) {
                            return new int[]{Integer.parseInt(parts[0]), Integer.parseInt(parts[1])};
                        }
                    } catch (Exception e) {
                    }
                    return null;
                }

                public static void setBallPosition(Context context, String ball, int x, int y) {
                    String key = ballPositionKey(ball);
                    if (key == null) {
                        return;
                    }
                    preferences(context).edit()
                            .putString(key, x + "," + y)
                            .apply();
                }

                public static void clearBallPosition(Context context, String ball) {
                    String key = ballPositionKey(ball);
                    if (key == null) {
                        return;
                    }
                    preferences(context).edit().remove(key).apply();
                }

                private static String ballPositionKey(String ball) {
                    if (BALL_VIDEO.equals(ball)) {
                        return KEY_BALL_POS_VIDEO;
                    }
                    if (BALL_SETTINGS.equals(ball)) {
                        return KEY_BALL_POS_SETTINGS;
                    }
                    if (BALL_NOTIFICATION.equals(ball)) {
                        return KEY_BALL_POS_NOTIFICATION;
                    }
                    return null;
                }

                public static final String BALL_VIDEO = "video";
                public static final String BALL_SETTINGS = "settings";
                public static final String BALL_NOTIFICATION = "notification";

/* 59 */        public static boolean isImmersiveBrowsingEnabled(Context context) {
/* 60 */            return preferences(context).getBoolean(KEY_IMMERSIVE_BROWSING, false);
                }

/* 64 */        public static void setImmersiveBrowsingEnabled(Context context, boolean z) {
/* 67 */            preferences(context).edit().putBoolean(KEY_IMMERSIVE_BROWSING, z).apply();
                }

                public static boolean isHideBottomBarOnScroll(Context context) {
                    return preferences(context).getBoolean(KEY_HIDE_BOTTOM_BAR_ON_SCROLL, true);
                }

                public static void setHideBottomBarOnScroll(Context context, boolean enabled) {
                    preferences(context).edit()
                            .putBoolean(KEY_HIDE_BOTTOM_BAR_ON_SCROLL, enabled)
                            .apply();
                }

                public static boolean isUpdatePromptDisabled(Context context) {
                    return preferences(context).getBoolean(KEY_UPDATE_PROMPT_DISABLED, false);
                }

                public static void setUpdatePromptDisabled(Context context, boolean disabled) {
                    preferences(context).edit()
                            .putBoolean(KEY_UPDATE_PROMPT_DISABLED, disabled)
                            .apply();
                }

                /* 2.0.6：弹窗里的「跳过此版本」只记住被跳过的那一版；
                   下次发布更高的版本时照常提示，不会一关到底。 */
                public static String getSkippedUpdateVersion(Context context) {
                    String version = preferences(context).getString(KEY_SKIPPED_UPDATE_VERSION, "");
                    return version == null ? "" : version;
                }

                public static void setSkippedUpdateVersion(Context context, String version) {
                    preferences(context).edit()
                            .putString(KEY_SKIPPED_UPDATE_VERSION, version == null ? "" : version)
                            .apply();
                }

                public static void clearSkippedUpdateVersion(Context context) {
                    preferences(context).edit()
                            .remove(KEY_SKIPPED_UPDATE_VERSION)
                            .apply();
                }

                /* 2.0.7：老版本（≤2.0.6）的「不再提示」写的是全局布尔，
                   升上来以后布尔还在，等于继续一关到底。这里一次性把它清掉并改记
                   「跳过当前这一版」——真正想永久关闭的人，长按版本行还能再关。 */
                public static boolean migrateLegacyUpdatePrompt(Context context) {
                    SharedPreferences prefs = preferences(context);
                    if (prefs.getBoolean(KEY_UPDATE_PROMPT_MIGRATED, false)) {
                        return false;
                    }
                    boolean changed = false;
                    if (prefs.getBoolean(KEY_UPDATE_PROMPT_DISABLED, false)) {
                        prefs.edit().putBoolean(KEY_UPDATE_PROMPT_DISABLED, false).apply();
                        changed = true;
                    }
                    prefs.edit().putBoolean(KEY_UPDATE_PROMPT_MIGRATED, true).apply();
                    return changed;
                }

                /* 1.6.17 顶部 logo 模式：字标 / 官方 logo（主题色）/ 官方 logo（原色） */
                public static int getTopLogoMode(Context context) {
                    int mode = preferences(context).getInt(KEY_TOP_LOGO_MODE, LOGO_MODE_WORDMARK);
                    return (mode < 0 || mode > 2) ? LOGO_MODE_WORDMARK : mode;
                }

                public static void setTopLogoMode(Context context, int mode) {
                    preferences(context).edit()
                            .putInt(KEY_TOP_LOGO_MODE, mode)
                            .apply();
                }

                public static String topLogoModeName(int mode) {
                    if (mode == LOGO_MODE_OFFICIAL_TINT) {
                        return "官方 logo · 跟随主题色";
                    }
                    if (mode == LOGO_MODE_OFFICIAL_ORIGINAL) {
                        return "官方 logo · 原色";
                    }
                    return "Batared 字标";
                }

                /* 底栏配置：逗号分隔的 "KEY:0|1"，顺序即显示顺序；首页与主页固定不参与 */
                public static String getBottomBarConfig(Context context) {
                    return normalizeBottomBarConfig(preferences(context)
                            .getString(KEY_BOTTOM_BAR_CONFIG, DEFAULT_BOTTOM_BAR_CONFIG));
                }

                public static void setBottomBarConfig(Context context, String config) {
                    preferences(context).edit()
                            .putString(KEY_BOTTOM_BAR_CONFIG, normalizeBottomBarConfig(config))
                            .apply();
                }

                /* 返回按显示顺序排列、已启用的底栏标签，例如 "LIVE,MESSAGES" */
                public static String getVisibleBottomBarTabs(Context context) {
                    StringBuilder builder = new StringBuilder();
                    for (String token : getBottomBarConfig(context).split(",")) {
                        String[] parts = token.split(":");
                        if (parts.length == 2 && "1".equals(parts[1])) {
                            if (builder.length() > 0) {
                                builder.append(',');
                            }
                            builder.append(parts[0]);
                        }
                    }
                    return builder.toString();
                }

                public static boolean isBottomBarTabEnabled(Context context, String key) {
                    return getVisibleBottomBarTabs(context).contains(key);
                }

                public static String normalizeBottomBarConfig(String config) {
                    java.util.ArrayList<String> order = new java.util.ArrayList<>();
                    java.util.HashMap<String, Boolean> flags = new java.util.HashMap<>();
                    if (config != null) {
                        for (String token : config.split(",")) {
                            String[] parts = token.split(":");
                            if (parts.length != 2) {
                                continue;
                            }
                            String key = parts[0].trim();
                            if (!isBottomBarTabKey(key) || flags.containsKey(key)) {
                                continue;
                            }
                            order.add(key);
                            flags.put(key, Boolean.valueOf("1".equals(parts[1].trim())));
                        }
                    }
                    for (String key : BOTTOM_BAR_TAB_KEYS) {
                        if (!flags.containsKey(key)) {
                            order.add(key);
                            flags.put(key, Boolean.TRUE);
                        }
                    }
                    StringBuilder builder = new StringBuilder();
                    for (String key : order) {
                        if (builder.length() > 0) {
                            builder.append(',');
                        }
                        builder.append(key).append(':').append(flags.get(key).booleanValue() ? '1' : '0');
                    }
                    return builder.toString();
                }

                private static boolean isBottomBarTabKey(String key) {
                    for (String candidate : BOTTOM_BAR_TAB_KEYS) {
                        if (candidate.equals(key)) {
                            return true;
                        }
                    }
                    return false;
                }


                /* ===== 2.1.0 增强功能 ===== */
                /* 纯净阅读：剥离评论、推荐、底栏，只留正文与图片 */
                public static final String KEY_CLEAN_READING = "clean_reading_v1";
                /* 内容过滤 */
                public static final String KEY_FILTER_KEYWORDS = "filter_keywords_v1";
                public static final String KEY_FILTER_AUTHORS = "filter_authors_v1";
                public static final String KEY_FILTER_ADS = "filter_ads_v1";
                /* 界面 */
                public static final String KEY_HIDE_WEB_HEADER = "hide_web_header_v1";
                /* 评论区增强 */

                public static boolean isCleanReadingEnabled(Context context) {
                    return preferences(context).getBoolean(KEY_CLEAN_READING, false);
                }

                public static void setCleanReadingEnabled(Context context, boolean z) {
                    preferences(context).edit().putBoolean(KEY_CLEAN_READING, z).apply();
                }

                public static String getFilterKeywords(Context context) {
                    String value = preferences(context).getString(KEY_FILTER_KEYWORDS, "");
                    return value == null ? "" : value;
                }

                public static void setFilterKeywords(Context context, String value) {
                    preferences(context).edit().putString(KEY_FILTER_KEYWORDS, value == null ? "" : value).apply();
                }

                public static String getFilterAuthors(Context context) {
                    String value = preferences(context).getString(KEY_FILTER_AUTHORS, "");
                    return value == null ? "" : value;
                }

                public static void setFilterAuthors(Context context, String value) {
                    preferences(context).edit().putString(KEY_FILTER_AUTHORS, value == null ? "" : value).apply();
                }

                public static boolean isFilterAdsEnabled(Context context) {
                    return preferences(context).getBoolean(KEY_FILTER_ADS, true);
                }

                public static void setFilterAdsEnabled(Context context, boolean z) {
                    preferences(context).edit().putBoolean(KEY_FILTER_ADS, z).apply();
                }

                public static boolean isHideWebHeader(Context context) {
                    return preferences(context).getBoolean(KEY_HIDE_WEB_HEADER, false);
                }

                public static void setHideWebHeader(Context context, boolean z) {
                    preferences(context).edit().putBoolean(KEY_HIDE_WEB_HEADER, z).apply();
                }

                /* ===== 2.1.4 护眼模式 =====
                   直接盖在窗口内容层上的一层半透明色膜，不改网页样式、不动系统亮度，
                   所以首页 / 笔记 / 设置页看起来是同一个色调。 */
                public static final String KEY_EYE_CARE_ENABLED = "eye_care_enabled_v1";
                public static final String KEY_EYE_CARE_COLOR = "eye_care_color_v1";
                public static final String KEY_EYE_CARE_STRENGTH = "eye_care_strength_v1";
                /* 默认暖米黄，跟纸质书内页接近 */
                public static final int EYE_CARE_DEFAULT_COLOR = 0xFFF3DCB2;
                public static final int EYE_CARE_DEFAULT_STRENGTH = 18;

                public static boolean isEyeCareEnabled(Context context) {
                    return preferences(context).getBoolean(KEY_EYE_CARE_ENABLED, false);
                }

                public static void setEyeCareEnabled(Context context, boolean z) {
                    preferences(context).edit().putBoolean(KEY_EYE_CARE_ENABLED, z).apply();
                }

                public static int getEyeCareColor(Context context) {
                    int value = preferences(context).getInt(KEY_EYE_CARE_COLOR, EYE_CARE_DEFAULT_COLOR);
                    /* 只保留 RGB，透明度统一由强度决定，避免存了半透明色之后越叠越淡 */
                    return 0xFF000000 | (value & 0x00FFFFFF);
                }

                public static void setEyeCareColor(Context context, int color) {
                    preferences(context).edit()
                            .putInt(KEY_EYE_CARE_COLOR, 0xFF000000 | (color & 0x00FFFFFF))
                            .apply();
                }

                public static int getEyeCareStrength(Context context) {
                    return clamp(preferences(context).getInt(KEY_EYE_CARE_STRENGTH,
                            EYE_CARE_DEFAULT_STRENGTH), 5, 60);
                }

                public static void setEyeCareStrength(Context context, int percent) {
                    preferences(context).edit()
                            .putInt(KEY_EYE_CARE_STRENGTH, clamp(percent, 5, 60))
                            .apply();
                }

                public static String eyeCareStrengthName(Context context) {
                    return getEyeCareStrength(context) + "%";
                }

                /* 色膜最终颜色：RGB 取用户所选，A 取强度（5%~60%） */
                public static int getEyeCareTintColor(Context context) {
                    int base = getEyeCareColor(context);
                    int alpha = Math.round(255f * getEyeCareStrength(context) / 100f);
                    return (base & 0x00FFFFFF) | ((alpha & 0xFF) << 24);
                }

                /* 护眼色名：预设色给中文名，自定义色显示十六进制 */
                public static String eyeCareColorName(Context context) {
                    int color = getEyeCareColor(context) & 0x00FFFFFF;
                    int[] presets = EYE_CARE_PRESETS;
                    String[] names = EYE_CARE_PRESET_NAMES;
                    for (int i = 0; i < presets.length; i++) {
                        if ((presets[i] & 0x00FFFFFF) == color) {
                            return names[i];
                        }
                    }
                    return String.format("#%06X", color);
                }

                /* 预设护眼色：暖米黄 / 豆沙绿 / 淡青 / 玫瑰 / 浅灰 / 茶褐 */
                public static final int[] EYE_CARE_PRESETS = {
                        0xFFF3DCB2, 0xFFC9E4CB, 0xFFCFE3F0, 0xFFF2DCDC, 0xFFE6E6E6, 0xFFE3D3C3};
                public static final String[] EYE_CARE_PRESET_NAMES = {
                        "暖米黄", "豆沙绿", "淡青", "浅玫瑰", "中性灰", "茶褐"};

                private static int clamp(int value, int min, int max) {
                    return value < min ? min : (value > max ? max : value);
                }

/* 70 */        private static SharedPreferences preferences(Context context) {
/* 71 */            return context.getSharedPreferences(PREFS_NAME, 0);
                }
            }
