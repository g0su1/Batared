            package com.batared;

            import android.app.Activity;
            import android.app.Dialog;
            import android.content.ActivityNotFoundException;
            import android.content.ClipData;
            import android.content.ClipboardManager;
            import android.content.ContentValues;
            import android.content.Intent;
            import android.content.pm.PackageManager;
            import android.content.res.ColorStateList;
            import android.graphics.Bitmap;
            import android.graphics.BitmapFactory;
            import android.graphics.Color;
            import android.graphics.Typeface;
            import android.graphics.drawable.ColorDrawable;
            import android.graphics.drawable.GradientDrawable;
            import android.media.MediaScannerConnection;
            import android.net.Uri;
            import android.os.Build;
            import android.os.Bundle;
            import android.os.Environment;
            import android.provider.MediaStore;
            import android.text.TextUtils;
            import android.text.Editable;
            import android.text.InputFilter;
            import android.text.InputType;
            import android.text.TextWatcher;
            import android.view.Gravity;
            import android.view.HapticFeedbackConstants;
            import android.view.MotionEvent;
            import android.view.View;
            import android.view.Window;
            import android.widget.Button;
            import android.widget.CompoundButton;
            import android.widget.EditText;
            import android.widget.FrameLayout;
            import android.widget.ImageView;
            import android.widget.LinearLayout;
            import android.widget.ScrollView;
            import android.widget.SeekBar;
            import android.widget.Switch;
            import android.widget.TextView;
            import android.widget.Toast;
            import java.io.BufferedReader;
            import java.io.File;
            import java.io.FileOutputStream;
            import java.io.InputStreamReader;
            import java.io.OutputStream;
            import java.net.HttpURLConnection;
            import java.net.URL;
            
            /* JADX INFO: loaded from: classes.dex */
/* 45 */    public class SettingsActivity extends Activity {
                private static final String ALIPAY_PACKAGE = "com.eg.android.AlipayGphone";
                private static final String ALIPAY_QR_URL = "https://qr.alipay.com/fkx11954raq5fqdad2rh489";
                private static final int BRAND_COLOR = Color.rgb(255, 36, 66);
                private static final int DISPLAY_BUILD_NUMBER = 234;
                private static final int SECRET_TAP_COUNT = 7;
                private static final long SECRET_TAP_WINDOW_MS = 1200;
                public static final String EXTRA_DARK_MODE = "extra_dark_mode";
                private static final String UPDATE_URL = UpdateConfig.CONFIG_URL;
                private static final String WECHAT_PACKAGE = "com.tencent.mm";
                private static final String WECHAT_PAY_URL = "wxp://f2f0pf4T7y5Zs-xk3ZJwJLItEbfqrzrQi0CaLSyJ4EQJMJs";
                private int cardBackground;
                private boolean darkMode;
                private int dividerColor;
                private int pageBackground;
                private int primaryText;
                private int secondaryText;
                private boolean updateCheckRunning;
                private FireworksOverlayView fireworksOverlay;
                private TextView bottomBarSummaryView;
                /* 2.1.5：外观与主题 / 护眼模式合并成单行后，用这两个引用就地刷新摘要 */
                private TextView appearanceSummaryView;
                private TextView eyeCareSummaryView;
                /* 2.1.6：阅读增强四项合并成一行后，靠它就地刷新摘要 */
                private TextView readingSummaryView;
                /* 2.1.7：内容过滤三项合并成一行；长按设置球跳转目标 */
                private TextView filterSummaryView;
                private TextView ballLongPressSummaryView;
                /* 2.1.5：从面板里跳到「自定义颜色」时先压住整页重建，否则 Activity 正在
                   recreate，新弹窗刚 show 出来就跟着一起没了 */
                private boolean suppressAppearanceRebuild;
                /* 建页时的主题色：面板里换了预设、又去自定义颜色里点了取消时，靠它判断
                   页面上的配色要不要重建一次 */
                private int brandColorAtBuild;
                private TextView accountSummaryView;
                private LinearLayout updateRow;
                private TextView updateLabelView;
                private TextView updateValueView;
                private ImageView updateChevron;
                private int brandColor = BRAND_COLOR;
                private int brandTapCount;
                private long lastBrandTapAt;

                @Override // android.app.Activity
/* 71 */        protected void onCreate(Bundle bundle) {
/* 72 */            super.onCreate(bundle);
/* 73 */            AppLog.init(getApplicationContext());
/* 74 */            AppLog.i("Settings", "open settings");
                    /* 2.1.8：和 2.0.1 之前一样，设置页跟着网页的深浅色走。
                       优先用主界面传来的网页主题，拿不到才退回系统深浅色。 */
                    this.darkMode = getIntent().hasExtra(EXTRA_DARK_MODE)
                            ? getIntent().getBooleanExtra(EXTRA_DARK_MODE, false)
                            : MainActivity.currentDarkMode(this);
/* 76 */            this.pageBackground = this.darkMode ? Color.rgb(10, 10, 10) : -1;
/* 77 */            int i = this.darkMode ? 26 : 247;
                    this.cardBackground = Color.rgb(i, i, i);
/* 78 */            int i2 = this.darkMode ? 242 : 35;
                    this.primaryText = Color.rgb(i2, i2, i2);
/* 79 */            int i3 = this.darkMode ? 168 : 122;
                    this.secondaryText = Color.rgb(i3, i3, i3);
/* 80 */            int i4 = this.darkMode ? 44 : 232;
                    this.dividerColor = Color.rgb(i4, i4, i4);
                    this.brandColor = ThemeColor.getPrimary(this);
                    this.brandColorAtBuild = this.brandColor;
/* 81 */            configureWindow();
/* 82 */            FrameLayout root = new FrameLayout(this);
                    root.addView(buildScreen(), new FrameLayout.LayoutParams(-1, -1));
                    this.fireworksOverlay = new FireworksOverlayView(this);
                    root.addView(this.fireworksOverlay,
                            new FrameLayout.LayoutParams(-1, -1));
                    setContentView(root);
                    /* 2.1.4：设置页也挂同一层护眼色膜，边调边能看到效果 */
                    EyeCareOverlay.attach(this);
                    /* 2.1.7：长按设置球选了「多账号」，进来就把账号面板弹出来 */
                    if (getIntent().getBooleanExtra("extra_open_accounts", false)) {
                        showAccountsDialog();
                    }
                }

/* 85 */        private void configureWindow() {
                    int i;
/* 86 */            Window window = getWindow();
/* 87 */            window.setStatusBarColor(this.pageBackground);
/* 88 */            window.setNavigationBarColor(this.pageBackground);
/* 90 */            if (this.darkMode) {
/* 90 */                i = 0;
                    } else {
                        i = 8192;
/* 94 */                if (Build.VERSION.SDK_INT >= 26) {
/* 95 */                    i = 8192 | 16;
                        }
                    }
/* 98 */            window.getDecorView().setSystemUiVisibility(i);
                }

/* 101 */       private LinearLayout buildScreen() {
/* 102 */           LinearLayout linearLayout = new LinearLayout(this);
/* 103 */           linearLayout.setOrientation(1);
/* 104 */           linearLayout.setBackgroundColor(this.pageBackground);
/* 106 */           linearLayout.addView(buildTopBar());
/* 108 */           ScrollView scrollView = new ScrollView(this);
/* 109 */           scrollView.setFillViewport(true);
/* 110 */           scrollView.setVerticalScrollBarEnabled(false);
/* 111 */           LinearLayout linearLayout2 = new LinearLayout(this);
/* 112 */           linearLayout2.setOrientation(1);
/* 113 */           linearLayout2.setPadding(dp(20), dp(12), dp(20), dp(30));
/* 114 */           scrollView.addView(linearLayout2, new FrameLayout.LayoutParams(-1, -2));
/* 117 */           linearLayout.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
/* 120 */           ImageView imageView = new ImageView(this);
/* 121 */           imageView.setImageResource(R.drawable.ic_launcher);
                    imageView.setClickable(true);
                    imageView.setFocusable(true);
                    imageView.setContentDescription("Batared 图标，连续点击可触发彩蛋");
                    imageView.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            handleBrandTap(view);
                        }
                    });
/* 122 */           LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(dp(78), dp(78));
/* 123 */           layoutParams.gravity = 1;
/* 124 */           layoutParams.topMargin = dp(10);
/* 125 */           linearLayout2.addView(imageView, layoutParams);
/* 127 */           TextView textView = new TextView(this);
/* 128 */           textView.setText(R.string.app_name);
/* 129 */           textView.setTextColor(this.brandColor);
/* 130 */           textView.setTextSize(28.0f);
/* 131 */           textView.setGravity(17);
/* 103 */           textView.setTypeface(null, 1);
/* 133 */           LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, -2);
/* 136 */           layoutParams2.topMargin = dp(10);
/* 137 */           linearLayout2.addView(textView, layoutParams2);
/* 139 */           TextView textView2 = new TextView(this);
/* 140 */           textView2.setText(R.string.app_slogan);
/* 141 */           textView2.setTextColor(this.brandColor);
/* 142 */           textView2.setTextSize(14.0f);
/* 143 */           textView2.setGravity(17);
/* 144 */           LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-1, -2);
/* 147 */           layoutParams3.topMargin = dp(4);
/* 148 */           linearLayout2.addView(textView2, layoutParams3);
/* 150 */           addSectionTitle(linearLayout2, "关于应用");
/* 151 */           LinearLayout linearLayoutCreateCard = createCard();
/* 152 */           TextView textView3 = new TextView(this);
/* 153 */           textView3.setText(R.string.app_intro);
/* 154 */           textView3.setTextColor(this.secondaryText);
/* 155 */           textView3.setTextSize(14.0f);
/* 156 */           textView3.setLineSpacing(dp(4), 1.0f);
/* 157 */           textView3.setPadding(dp(16), dp(16), dp(16), dp(16));
/* 158 */           linearLayoutCreateCard.addView(textView3, new LinearLayout.LayoutParams(-1, -2));
/* 161 */           linearLayout2.addView(linearLayoutCreateCard, new LinearLayout.LayoutParams(-1, -2));
                    /* 2.1.8：多账号放在「关于应用」下面，应用介绍之后、浏览设置之前 */
                    LinearLayout accountCard = createCard();
                    this.accountSummaryView = addInfoRow(accountCard, "多账号",
                            currentAccountName(), true, new View.OnClickListener() {
                                @Override // android.view.View.OnClickListener
                                public void onClick(View view) {
                                    SettingsActivity.this.showAccountsDialog();
                                }
                            });
                    /* 2.1.9：和上一张「关于应用」卡片拉开间距，避免两张卡片贴在一起 */
                    LinearLayout.LayoutParams accountParams = new LinearLayout.LayoutParams(-1, -2);
                    accountParams.topMargin = dp(12);
                    linearLayout2.addView(accountCard, accountParams);
/* 165 */           addSectionTitle(linearLayout2, "浏览设置");
/* 166 */           LinearLayout linearLayoutCreateCard2 = createCard();
                    /* ===== 2.1.5 合并：主题色 / 原生主题 / 顶部 Logo → 一行「外观与主题」 ===== */
                    this.appearanceSummaryView = addInfoRow(linearLayoutCreateCard2, "外观与主题",
                            appearanceSummary(), true, new View.OnClickListener() {
                                @Override // android.view.View.OnClickListener
                                public void onClick(View view) {
                                    SettingsActivity.this.showAppearanceDialog();
                                }
                            });
                    /* 2.0.17：触感反馈升级为全局交互反馈（底栏 / 悬浮球 / 设置开关） */
                    addSwitchRow(linearLayoutCreateCard2, "触感反馈",
                            null,
                            AppSettings.isHapticFeedbackEnabled(this),
                            new CompoundButton.OnCheckedChangeListener() {
                                @Override // android.widget.CompoundButton.OnCheckedChangeListener
                                public void onCheckedChanged(CompoundButton compoundButton, boolean enabled) {
                                    /* 2.1.5：开关自身的点击震动由 addSwitchRow 统一给，这里不再补 DONE，
                                       否则一次点击会连震两下 */
                                    AppSettings.setHapticFeedbackEnabled(SettingsActivity.this, enabled);
                                }
                            });
                    /* 2.1.6：笔记工具从「评论与工具」挪进浏览设置 */
                    addInfoRow(linearLayoutCreateCard2, "笔记工具",
                            "导出 / 下载 / 摘要 / 诊断", true,
                            new View.OnClickListener() {
                                @Override // android.view.View.OnClickListener
                                public void onClick(View view) {
                                    if (MainActivity.canOpenToolkit()) {
                                        SettingsActivity.this.finish();
                                        MainActivity.openToolkitFromSettings();
                                    } else {
                                        toast("先回到 App 打开任意一篇笔记，再点这里\n也可以长按右下角设置球");
                                    }
                                }
                            });
                    /* 2.2.0：标签栏显隐独立入口，直接管理底部「直播/点点/消息」的显隐 */
                    this.bottomBarSummaryView = addInfoRow(linearLayoutCreateCard2, "标签栏显隐",
                            bottomBarSummary(), true, new View.OnClickListener() {
                                @Override // android.view.View.OnClickListener
                                public void onClick(View view) {
                                    SettingsActivity.this.showBottomBarSettingsDialog();
                                }
                            });
                    /* 2.1.7：护眼模式从「显示」并进来 */
                    addEyeCareRow(linearLayoutCreateCard2);
                    /* 2.1.7：阅读增强从单独分组并进来 */
                    this.readingSummaryView = addInfoRow(linearLayoutCreateCard2, "阅读增强",
                            readingSummary(), true, new View.OnClickListener() {
                                @Override // android.view.View.OnClickListener
                                public void onClick(View view) {
                                    SettingsActivity.this.showReadingDialog();
                                }
                            });
/* 186 */           linearLayout2.addView(linearLayoutCreateCard2, new LinearLayout.LayoutParams(-1, -2));

                    /* ===== 2.1.7 内容过滤三项合并成一行，紧跟浏览设置 ===== */
                    LinearLayout filterCard = createCard();
                    this.filterSummaryView = addInfoRow(filterCard, "内容过滤",
                            filterSummary(), true, new View.OnClickListener() {
                                @Override // android.view.View.OnClickListener
                                public void onClick(View view) {
                                    SettingsActivity.this.showFilterDialog();
                                }
                            });
                    LinearLayout.LayoutParams filterParams =
                            new LinearLayout.LayoutParams(-1, -2);
                    filterParams.topMargin = dp(12);
                    linearLayout2.addView(filterCard, filterParams);

/* 190 */           addSectionTitle(linearLayout2, "使用与支持");
/* 191 */           LinearLayout linearLayoutCreateCard3 = createCard();
/* 192 */           addCurrentVersionRow(linearLayoutCreateCard3);
/* 203 */           addInfoRow(linearLayoutCreateCard3, "悬浮球设置", "查看", true, new View.OnClickListener() { // from class: com.batared.SettingsActivity.3
                        @Override // android.view.View.OnClickListener
/* 210 */               public void onClick(View view) {
/* 47 */                    SettingsActivity.this.showFloatingBallSettingsDialog();
                        }
                    });
/* 214 */           addInfoRow(linearLayoutCreateCard3, "下载管理", "查看", true, new View.OnClickListener() { // from class: com.batared.SettingsActivity.4
                        @Override // android.view.View.OnClickListener
/* 221 */               public void onClick(View view) {
/* 222 */                   Intent intent = new Intent(SettingsActivity.this, (Class<?>) DownloadManagerActivity.class);
/* 225 */                   intent.putExtra("extra_dark_mode", SettingsActivity.this.darkMode);
/* 228 */                   SettingsActivity.this.startActivity(intent);
                        }
                    });
/* 231 */           addInfoRow(linearLayoutCreateCard3, "导出日志", "分享/保存", true, new View.OnClickListener() { // from class: com.batared.SettingsActivity.5
                        @Override // android.view.View.OnClickListener
/* 238 */               public void onClick(View view) {
/* 47 */                    SettingsActivity.this.exportLog();
                        }
                    });
/* 242 */           addInfoRow(linearLayoutCreateCard3, "使用说明与免责声明", "查看", true, new View.OnClickListener() { // from class: com.batared.SettingsActivity.6
                        @Override // android.view.View.OnClickListener
/* 249 */               public void onClick(View view) {
/* 47 */                    SettingsActivity.this.showAgreementDialog();
                        }
                    });
/* 2.2.0 */        /* r9：按需求去掉「官方 QQ 群」「请作者喝杯咖啡」两行 */
/* 2.1.0 */        addInfoRow(linearLayoutCreateCard3, "项目支持", "项目赞助 / 技术支持", true, new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
/* 2.1.0 */            public void onClick(View view) {
                            SettingsActivity.this.showSupportersDialog();
                        }
                    });
/* 275 */           linearLayout2.addView(linearLayoutCreateCard3, new LinearLayout.LayoutParams(-1, -2));
/* 279 */           TextView textView4 = new TextView(this);
/* 280 */           textView4.setText("Batared · 让浏览回归纯粹");
/* 281 */           textView4.setTextColor(this.secondaryText);
/* 282 */           textView4.setTextSize(12.0f);
/* 283 */           textView4.setGravity(17);
/* 284 */           LinearLayout.LayoutParams layoutParams4 = new LinearLayout.LayoutParams(-1, -2);
/* 287 */           layoutParams4.topMargin = dp(24);
/* 288 */           linearLayout2.addView(textView4, layoutParams4);
/* 290 */           TextView textView5 = new TextView(this);
/* 291 */           textView5.setText("以后长按底栏「主页」可再次进入设置");
/* 292 */           textView5.setTextColor(this.secondaryText);
/* 293 */           textView5.setTextSize(12.0f);
/* 294 */           textView5.setGravity(17);
/* 295 */           LinearLayout.LayoutParams layoutParams5 = new LinearLayout.LayoutParams(-1, -2);
/* 298 */           layoutParams5.topMargin = dp(8);
/* 299 */           linearLayout2.addView(textView5, layoutParams5);
/* 300 */           return linearLayout;
                }

                private void handleBrandTap(View icon) {
                    long now = System.currentTimeMillis();
                    if (now - this.lastBrandTapAt > SECRET_TAP_WINDOW_MS) {
                        this.brandTapCount = 0;
                    }
                    this.lastBrandTapAt = now;
                    this.brandTapCount++;

                    icon.animate().cancel();
                    icon.setScaleX(0.92f);
                    icon.setScaleY(0.92f);
                    icon.animate().scaleX(1.0f).scaleY(1.0f)
                            .setDuration(110).start();

                    if (this.brandTapCount < SECRET_TAP_COUNT) {
                        return;
                    }

                    this.brandTapCount = 0;
                    icon.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                    if (this.fireworksOverlay != null) {
                        this.fireworksOverlay.launch();
                    }
                    AppLog.i("Settings", "secret fireworks triggered");
                    Toast.makeText(this, "🎉 彩蛋触发：Batared 烟花庆典！",
                            Toast.LENGTH_SHORT).show();
                }

/* 303 */       private LinearLayout buildTopBar() {
/* 304 */           LinearLayout linearLayout = new LinearLayout(this);
/* 305 */           linearLayout.setOrientation(0);
/* 306 */           linearLayout.setGravity(16);
/* 305 */           linearLayout.setPadding(dp(6), 0, dp(16), 0);
/* 308 */           linearLayout.setBackgroundColor(this.pageBackground);
/* 309 */           linearLayout.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(56)));
/* 312 */           ImageView imageView = new ImageView(this);
                    /* 2.1.5：换成圆头把手的细线返回箭头（原来那个是实心材料箭头，边缘发硬），
                       外圈加一层圆形涟漪，点下去有反馈 */
/* 313 */           imageView.setImageResource(R.drawable.ic_back_round);
/* 314 */           imageView.setImageTintList(ColorStateList.valueOf(this.primaryText));
                    imageView.setPadding(dp(11), dp(11), dp(11), dp(11));
                    imageView.setBackgroundResource(R.drawable.bg_icon_ripple);
/* 315 */           imageView.setContentDescription("返回");
/* 316 */           imageView.setClickable(true);
/* 317 */           imageView.setFocusable(true);
/* 318 */           imageView.setOnClickListener(new View.OnClickListener() { // from class: com.batared.SettingsActivity.9
                        @Override // android.view.View.OnClickListener
/* 320 */               public void onClick(View view) {
                            Haptics.play(SettingsActivity.this, Haptics.TAP);
/* 321 */                   SettingsActivity.this.finish();
                        }
                    });
/* 324 */           linearLayout.addView(imageView, new LinearLayout.LayoutParams(dp(44), dp(44)));
/* 326 */           TextView textView = new TextView(this);
/* 327 */           textView.setText("设置");
/* 328 */           textView.setTextColor(this.primaryText);
/* 329 */           textView.setTextSize(20.0f);
/* 316 */           textView.setTypeface(null, 1);
/* 331 */           LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, -2);
/* 334 */           layoutParams.leftMargin = dp(4);
/* 335 */           linearLayout.addView(textView, layoutParams);
/* 336 */           return linearLayout;
                }

/* 339 */       private void addSectionTitle(LinearLayout linearLayout, String str) {
/* 340 */           TextView textView = new TextView(this);
/* 341 */           textView.setText(str);
/* 342 */           textView.setTextColor(this.secondaryText);
/* 343 */           textView.setTextSize(13.0f);
/* 344 */           textView.setTypeface(null, 1);
/* 345 */           LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
/* 348 */           layoutParams.topMargin = dp(24);
/* 349 */           layoutParams.bottomMargin = dp(8);
/* 350 */           linearLayout.addView(textView, layoutParams);
                }

/* 353 */       private LinearLayout createCard() {
/* 354 */           LinearLayout linearLayout = new LinearLayout(this);
/* 355 */           linearLayout.setOrientation(1);
/* 356 */           linearLayout.setBackground(roundedBackground(this.cardBackground, dp(16)));
/* 357 */           return linearLayout;
                }

/* 365 */       private TextView addInfoRow(LinearLayout linearLayout, String str, String str2, boolean z, View.OnClickListener onClickListener) {
/* 366 */           if (linearLayout.getChildCount() > 0) {
/* 367 */               View view = new View(this);
/* 368 */               view.setBackgroundColor(this.dividerColor);
/* 369 */               LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, dp(1));
/* 371 */               layoutParams.leftMargin = dp(16);
/* 372 */               layoutParams.rightMargin = dp(16);
/* 373 */               linearLayout.addView(view, layoutParams);
                    }
/* 376 */           LinearLayout linearLayout2 = new LinearLayout(this);
/* 377 */           linearLayout2.setOrientation(0);
/* 378 */           linearLayout2.setGravity(16);
/* 379 */           linearLayout2.setMinimumHeight(dp(56));
/* 377 */           linearLayout2.setPadding(dp(16), 0, dp(12), 0);
/* 381 */           linearLayout2.setClickable(z);
/* 382 */           linearLayout2.setFocusable(z);
/* 383 */                               if (z && onClickListener != null) {
                            /* 2.1.5：震动从「按下」挪到「按下并抬起成一次点击」——
                               原来滑设置页时手指蹭到哪一行就震一下，划两屏能震十几次；
                               现在只有真正点中（没被滑动取消）的那一次会震。 */
                            final View.OnClickListener click = onClickListener;
                            linearLayout2.setOnClickListener(new View.OnClickListener() {
                                @Override // android.view.View.OnClickListener
                                public void onClick(View view) {
                                    Haptics.play(view.getContext(), Haptics.TAP);
                                    click.onClick(view);
                                }
                            });
                    }
/* 387 */           TextView textView = new TextView(this);
/* 388 */           textView.setText(str);
/* 389 */           textView.setTextColor(this.primaryText);
/* 390 */           textView.setTextSize(15.0f);
/* 391 */           linearLayout2.addView(textView, new LinearLayout.LayoutParams(0, -2, 1.0f));
/* 394 */           TextView textView2 = new TextView(this);
/* 395 */           textView2.setText(str2);
/* 396 */           textView2.setTextColor(this.secondaryText);
/* 397 */           textView2.setTextSize(14.0f);
/* 398 */           textView2.setGravity(8388613);
/* 399 */           textView2.setMaxLines(1);
/* 400 */           textView2.setEllipsize(TextUtils.TruncateAt.END);
                    /* 2.1.5：摘要太长会把左边标题压成 0 宽——「笔记工具」那行整行只剩一句灰字
                       就是这么消失的。给摘要封个宽度上限，超了走省略号，标题不再被挤没。 */
                    textView2.setMaxWidth(Math.round(
                            getResources().getDisplayMetrics().widthPixels * 0.56f));
/* 401 */           linearLayout2.addView(textView2, new LinearLayout.LayoutParams(-2, -2));
/* 405 */           if (z) {
/* 406 */               ImageView imageView = new ImageView(this);
/* 407 */               imageView.setImageResource(R.drawable.ic_chevron_right);
/* 408 */               imageView.setImageTintList(ColorStateList.valueOf(this.secondaryText));
/* 409 */               LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(dp(20), dp(20));
/* 411 */               layoutParams2.leftMargin = dp(6);
/* 412 */               linearLayout2.addView(imageView, layoutParams2);
                    }
/* 415 */           linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(-1, -2));
                    return textView2;
                }

/* 425 */       private void addSwitchRow(LinearLayout linearLayout, String str, String str2, boolean z, CompoundButton.OnCheckedChangeListener onCheckedChangeListener) {
/* 426 */           if (linearLayout.getChildCount() > 0) {
/* 427 */               View view = new View(this);
/* 428 */               view.setBackgroundColor(this.dividerColor);
/* 429 */               LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, dp(1));
/* 431 */               layoutParams.leftMargin = dp(16);
/* 432 */               layoutParams.rightMargin = dp(16);
/* 433 */               linearLayout.addView(view, layoutParams);
                    }
                    /* 2.0.18：副标题可空——传 null 就只显示标题，行高收到 56dp，和信息行一致 */
                    boolean hasSub = str2 != null && str2.length() > 0;
/* 436 */           LinearLayout linearLayout2 = new LinearLayout(this);
/* 437 */           linearLayout2.setOrientation(0);
/* 438 */           linearLayout2.setGravity(16);
/* 439 */           linearLayout2.setMinimumHeight(dp(hasSub ? 66 : 56));
/* 440 */           linearLayout2.setPadding(dp(16), hasSub ? dp(8) : 0, dp(12), hasSub ? dp(8) : 0);
/* 442 */           LinearLayout linearLayout3 = new LinearLayout(this);
/* 443 */           linearLayout3.setOrientation(1);
/* 445 */           TextView textView = new TextView(this);
/* 446 */           textView.setText(str);
/* 447 */           textView.setTextColor(this.primaryText);
/* 448 */           textView.setTextSize(15.0f);
/* 449 */           linearLayout3.addView(textView, new LinearLayout.LayoutParams(-1, -2));
                    if (hasSub) {
/* 453 */               TextView textView2 = new TextView(this);
/* 454 */               textView2.setText(str2);
/* 455 */               textView2.setTextColor(this.secondaryText);
/* 456 */               textView2.setTextSize(12.0f);
/* 457 */               LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, -2);
/* 460 */               layoutParams2.topMargin = dp(2);
/* 461 */               linearLayout3.addView(textView2, layoutParams2);
                    }
/* 463 */           linearLayout2.addView(linearLayout3, new LinearLayout.LayoutParams(0, -2, 1.0f));
/* 466 */           Switch r11 = new Switch(this);
/* 467 */           r11.setChecked(z);
/* 437 */           int[][] iArr = {new int[]{android.R.attr.state_checked}, new int[0]};
/* 472 */           r11.setThumbTintList(new ColorStateList(iArr, new int[]{this.brandColor, Color.rgb(185, 185, 185)}));
/* 475 */           r11.setTrackTintList(new ColorStateList(iArr, new int[]{ThemeColor.withAlpha(this.brandColor, 80), Color.argb(55, 140, 140, 140)}));
/* 481 */           /* 2.1.5：震动挂在「真的切换了」这一刻，不再挂 ACTION_DOWN——
                       原来手指在设置页上下滑动、蹭到开关就先震一下，一路划一路震 */
                    final CompoundButton.OnCheckedChangeListener changed = onCheckedChangeListener;
                    r11.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                        @Override // android.widget.CompoundButton.OnCheckedChangeListener
                        public void onCheckedChanged(CompoundButton compoundButton, boolean checked) {
                            Haptics.play(compoundButton.getContext(), Haptics.TAP);
                            if (changed != null) {
                                changed.onCheckedChanged(compoundButton, checked);
                            }
                        }
                    });
/* 482 */           linearLayout2.addView(r11, new LinearLayout.LayoutParams(-2, -2));
/* 486 */           linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(-1, -2));
                }

                /* 1.6.12 当前版本行：点击检查更新并弹出更新窗口；关闭提示后变成纯信息行 */
                private void addCurrentVersionRow(LinearLayout card) {
                    if (card.getChildCount() > 0) {
                        View divider = new View(this);
                        divider.setBackgroundColor(this.dividerColor);
                        LinearLayout.LayoutParams dividerParams =
                                new LinearLayout.LayoutParams(-1, dp(1));
                        dividerParams.leftMargin = dp(16);
                        dividerParams.rightMargin = dp(16);
                        card.addView(divider, dividerParams);
                    }
                    LinearLayout row = new LinearLayout(this);
                    row.setOrientation(0);
                    row.setGravity(16);
                    row.setMinimumHeight(dp(56));
                    row.setPadding(dp(16), 0, dp(12), 0);

                    TextView label = new TextView(this);
                    label.setText("当前版本");
                    label.setTextColor(this.primaryText);
                    label.setTextSize(15.0f);
                    label.setMaxLines(1);
                    label.setEllipsize(TextUtils.TruncateAt.END);
                    row.addView(label, new LinearLayout.LayoutParams(0, -2, 1.0f));

                    TextView value = new TextView(this);
                    value.setText(getVersionLabel());
                    value.setTextColor(this.secondaryText);
                    value.setTextSize(14.0f);
                    value.setGravity(8388613);
                    value.setMaxLines(1);
                    value.setEllipsize(TextUtils.TruncateAt.END);
                    row.addView(value, new LinearLayout.LayoutParams(-2, -2));

                    ImageView chevron = new ImageView(this);
                    chevron.setImageResource(R.drawable.ic_chevron_right);
                    chevron.setImageTintList(ColorStateList.valueOf(this.secondaryText));
                    LinearLayout.LayoutParams chevronParams =
                            new LinearLayout.LayoutParams(dp(20), dp(20));
                    chevronParams.leftMargin = dp(6);
                    row.addView(chevron, chevronParams);

                    row.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            /* 2.0.7：关闭提示后整行仍可点，点一下说明原因，
                               不再是「点了没反应」。 */
                            if (AppSettings.isUpdatePromptDisabled(SettingsActivity.this)) {
                                Toast.makeText(SettingsActivity.this,
                                        "更新提示已关闭，长按这一行可以重新开启",
                                        Toast.LENGTH_SHORT).show();
                                return;
                            }
                            checkForUpdatesManually();
                        }
                    });
                    row.setOnLongClickListener(new View.OnLongClickListener() {
                        @Override // android.view.View.OnLongClickListener
                        public boolean onLongClick(View view) {
                            showUpdateOptionsDialog();
                            return true;
                        }
                    });

                    card.addView(row, new LinearLayout.LayoutParams(-1, -2));
                    this.updateRow = row;
                    this.updateLabelView = label;
                    this.updateValueView = value;
                    this.updateChevron = chevron;
                    refreshUpdateRowState();
                }

                private void refreshUpdateRowState() {
                    boolean disabled = AppSettings.isUpdatePromptDisabled(this);
                    String skipped = AppSettings.getSkippedUpdateVersion(this);
                    if (this.updateChevron != null) {
                        this.updateChevron.setVisibility(disabled ? View.GONE : View.VISIBLE);
                    }
                    if (this.updateRow != null) {
                        this.updateRow.setClickable(true);
                        this.updateRow.setFocusable(true);
                    }
                    if (this.updateLabelView != null) {
                        if (disabled) {
                            this.updateLabelView.setText("当前版本 · 提示已关闭");
                        } else if (!skipped.isEmpty()) {
                            this.updateLabelView.setText("当前版本 · 跳过 " + skipped);
                        } else {
                            this.updateLabelView.setText("当前版本");
                        }
                    }
                    if (this.updateValueView != null) {
                        this.updateValueView.setText(getVersionLabel());
                    }
                }

                /* 2.0.7：长按版本行 = 更新提示的总管理入口。
                   「跳过某一版」和「永久关闭」是两件事，这里分开列出来，当前状态一目了然。 */
                private void showUpdateOptionsDialog() {
                    final String skipped = AppSettings.getSkippedUpdateVersion(this);
                    final boolean disabled = AppSettings.isUpdatePromptDisabled(this);
                    final boolean hasSkipped = !skipped.isEmpty();
                    String[] items = hasSkipped
                            ? new String[]{"取消跳过 " + skipped, disabled ? "重新开启更新提示" : "关闭更新提示"}
                            : new String[]{disabled ? "重新开启更新提示" : "关闭更新提示"};
                    new android.app.AlertDialog.Builder(this)
                            .setTitle("更新提示")
                            .setItems(items, new android.content.DialogInterface.OnClickListener() {
                                @Override // android.content.DialogInterface.OnClickListener
                                public void onClick(android.content.DialogInterface dialogInterface, int which) {
                                    if (hasSkipped && which == 0) {
                                        AppSettings.clearSkippedUpdateVersion(SettingsActivity.this);
                                        refreshUpdateRowState();
                                        Toast.makeText(SettingsActivity.this,
                                                "已取消跳过，下次进入会重新提示",
                                                Toast.LENGTH_SHORT).show();
                                        return;
                                    }
                                    if (AppSettings.isUpdatePromptDisabled(SettingsActivity.this)) {
                                        showEnableUpdatePromptDialog();
                                    } else {
                                        showDisableUpdatePromptDialog();
                                    }
                                }
                            })
                            .show();
                }

                private void showEnableUpdatePromptDialog() {
                    new android.app.AlertDialog.Builder(this)
                            .setTitle("重新开启更新提示")
                            .setMessage("开启后，检测到新版本时会再次弹出更新窗口。")
                            .setPositiveButton("开启", new android.content.DialogInterface.OnClickListener() {
                                @Override // android.content.DialogInterface.OnClickListener
                                public void onClick(android.content.DialogInterface dialogInterface, int i) {
                                    AppSettings.setUpdatePromptDisabled(SettingsActivity.this, false);
                                    refreshUpdateRowState();
                                    Toast.makeText(SettingsActivity.this, "已重新开启更新提示",
                                            Toast.LENGTH_SHORT).show();
                                }
                            })
                            .setNegativeButton("取消", null)
                            .show();
                }

                /* 2.0.6：总开关的关闭入口挪到长按。弹窗里的「跳过此版本」只影响那一版。 */
                private void showDisableUpdatePromptDialog() {
                    new android.app.AlertDialog.Builder(this)
                            .setTitle("关闭更新提示")
                            .setMessage("关闭后即使发布了新版本也不会再弹窗，"
                                    + "检查更新也会一起停用。\n"
                                    + "只是不想被打断的话，可以留在更新弹窗里点「跳过此版本」。")
                            .setPositiveButton("关闭", new android.content.DialogInterface.OnClickListener() {
                                @Override // android.content.DialogInterface.OnClickListener
                                public void onClick(android.content.DialogInterface dialogInterface, int i) {
                                    AppSettings.setUpdatePromptDisabled(SettingsActivity.this, true);
                                    refreshUpdateRowState();
                                    Toast.makeText(SettingsActivity.this, "已关闭更新提示，长按可重新开启",
                                            Toast.LENGTH_SHORT).show();
                                }
                            })
                            .setNegativeButton("取消", null)
                            .show();
                }

/* 492 */       private String getVersionLabel() {
                    try {
/* 494 */               return getPackageManager().getPackageInfo(getPackageName(), 0).versionName + " (" + DISPLAY_BUILD_NUMBER + ")";
                    } catch (PackageManager.NameNotFoundException e) {
/* 496 */               return "未知";
                    }
                }

                /* JADX INFO: Access modifiers changed from: private */
/* 500 */       public void checkForUpdatesManually() {
/* 501 */           if (this.updateCheckRunning) {
/* 502 */               return;
                    }
/* 504 */           this.updateCheckRunning = true;
/* 505 */           final String currentVersionName = getCurrentVersionName();
                    new Thread(new Runnable() {
                        @Override // java.lang.Runnable
                        public void run() {
                            HttpURLConnection connection = null;
                            try {
                                connection = (HttpURLConnection) new URL(SettingsActivity.UPDATE_URL).openConnection();
                                connection.setConnectTimeout(10000);
                                connection.setReadTimeout(10000);
                                connection.setInstanceFollowRedirects(true);
                                connection.setRequestProperty("User-Agent", "Batared/" + currentVersionName);
                                connection.setRequestProperty("Accept", "application/json");
                                int responseCode = connection.getResponseCode();
                                if (responseCode != 200) {
                                    throw new IllegalStateException("HTTP " + responseCode);
                                }
                                StringBuilder builder = new StringBuilder();
                                try (BufferedReader reader = new BufferedReader(
                                        new InputStreamReader(connection.getInputStream(), "UTF-8"))) {
                                    String line;
                                    while ((line = reader.readLine()) != null) {
                                        builder.append(line);
                                    }
                                }
                                UpdateConfig config = UpdateConfig.parse(builder.toString());
                                final String latestVersion = config.latestVersion;
                                final String notice = config.notice;
                                AppLog.i("Update", "manual current=" + currentVersionName
                                        + " latest=" + latestVersion + " noticeLength=" + notice.length());
                                final boolean hasUpdate = !latestVersion.isEmpty()
                                        && compareVersions(currentVersionName, latestVersion) < 0;
                                runOnUiThread(() -> {
                                    updateCheckRunning = false;
                                    if (!hasUpdate) {
                                        Toast.makeText(SettingsActivity.this,
                                                "当前已是最新版本 " + currentVersionName,
                                                Toast.LENGTH_SHORT).show();
                                        return;
                                    }
                                    UpdatePrompt.show(SettingsActivity.this, currentVersionName,
                                            config, new UpdatePrompt.OnMutedListener() {
                                                @Override // com.batared.UpdatePrompt.OnMutedListener
                                                public void onMuted() {
                                                    refreshUpdateRowState();
                                                }
                                            });
                                });
                            } catch (Exception e) {
                                AppLog.e("Update", "manual check failed", e);
                                runOnUiThread(() -> {
                                    updateCheckRunning = false;
                                    Toast.makeText(SettingsActivity.this,
                                            "检查更新失败，请稍后重试", Toast.LENGTH_SHORT).show();
                                });
                            } finally {
                                if (connection != null) {
                                    connection.disconnect();
                                }
                            }
                        }
                    }, "Batared-manual-update").start();
                }

/* 589 */       private String getCurrentVersionName() {
                    try {
/* 591 */               return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
                    } catch (Exception e) {
/* 594 */               return "0";
                    }
                }

                /* JADX INFO: Access modifiers changed from: private */
/* 598 */       public int compareVersions(String str, String str2) {
                    if (str == null) {
/* 599 */               str = "0";
                    }
/* 602 */           if (str2 == null) {
/* 599 */               str2 = "0";
                    }
/* 605 */           String[] strArrSplit = str.split("[^0-9]+");
/* 606 */           String[] strArrSplit2 = str2.split("[^0-9]+");
/* 607 */           int iMax = Math.max(strArrSplit.length, strArrSplit2.length);
                    for (int i = 0; i < iMax; i++) {
/* 609 */               int versionPart = parseVersionPart(strArrSplit, i);
/* 610 */               int versionPart2 = parseVersionPart(strArrSplit2, i);
/* 611 */               if (versionPart != versionPart2) {
                            return versionPart < versionPart2 ? -1 : 1;
                        }
                    }
/* 608 */           return 0;
                }

/* 618 */       private int parseVersionPart(String[] strArr, int i) {
/* 619 */           if (i >= strArr.length || strArr[i].isEmpty()) {
                        return 0;
                    }
                    try {
/* 623 */               return Integer.parseInt(strArr[i]);
                    } catch (Exception e) {
                        return 0;
                    }
                }

                /* JADX INFO: Access modifiers changed from: private */
/* 629 */       public void openQqGroup() {
/* 630 */           String string = getString(R.string.official_qq_group);
/* 631 */           Intent intent = new Intent("android.intent.action.VIEW", Uri.parse("mqqapi://card/show_pslcard?src_type=internal&version=1&uin=" + string + "&card_type=group&source=qrcode"));
/* 635 */           intent.setPackage("com.tencent.mobileqq");
                    try {
/* 637 */               startActivity(intent);
                    } catch (ActivityNotFoundException e) {
/* 640 */               ClipboardManager clipboardManager = (ClipboardManager) getSystemService("clipboard");
/* 641 */               if (clipboardManager != null) {
/* 642 */                   clipboardManager.setPrimaryClip(ClipData.newPlainText("QQ群", string));
                        }
/* 647 */               Toast.makeText(this, "未检测到 QQ，群号已复制：" + string, 1).show();
                    }
                }

                /* JADX INFO: Access modifiers changed from: private */
/* 652 */       public void exportLog() {
                    try {
                        File fileCreateExportFile = AppLog.createExportFile(this);
/* 653 */               AppLog.i("Settings", "export log " + fileCreateExportFile.getAbsolutePath());
/* 655 */               Uri uriForFile = LogFileProvider.getUriForFile(this, fileCreateExportFile);
/* 656 */               Intent intent = new Intent("android.intent.action.SEND");
/* 657 */               intent.setType("text/plain");
/* 658 */               intent.putExtra("android.intent.extra.STREAM", uriForFile);
/* 659 */               intent.putExtra("android.intent.extra.SUBJECT", "Batared 运行日志");
/* 660 */               intent.addFlags(1);
/* 661 */               startActivity(Intent.createChooser(intent, "导出日志"));
                    } catch (Exception e) {
/* 653 */               AppLog.e("Settings", "export log failed", e);
/* 667 */               Toast.makeText(this, "导出失败：" + e.getMessage(), 1).show();
                    }
                }

                /* 2.0.16：多账号 —— 每个账号独立保存 Cookie，切换后主界面重载，互不影响 */
                private String effectiveAccountId() {
                    String applied = AccountStore.getAppliedId(this);
                    if (applied != null && !applied.isEmpty()) {
                        return applied;
                    }
                    String cur = AccountStore.getCurrentId(this);
                    return cur == null ? "" : cur;
                }

                private String currentAccountName() {
                    AccountStore.Account a = AccountStore.find(
                            AccountStore.load(this), effectiveAccountId());
                    return a == null ? "未设置" : a.name;
                }

                private void refreshAccountSummary() {
                    if (this.accountSummaryView != null) {
                        this.accountSummaryView.setText(currentAccountName());
                    }
                }

                /* ---------- 2.0.18：账号相关弹窗统一成应用内卡片 ----------
                   原来用系统 AlertDialog（重命名 / 删除 / 长按操作），配色和设置页完全不是一套；
                   这里统一成圆角卡片 + 主题色按钮 + 深色模式跟随。 */
                private interface ConfirmAction {
                    boolean onConfirm();
                }

                private Dialog newCardDialog() {
                    Dialog dialog = new Dialog(this);
                    dialog.requestWindowFeature(1);
                    dialog.setCancelable(true);
                    dialog.setCanceledOnTouchOutside(true);
                    return dialog;
                }

                private LinearLayout newDialogCard(int padTop, int padBottom) {
                    LinearLayout card = new LinearLayout(this);
                    card.setOrientation(1);
                    card.setPadding(dp(20), dp(padTop), dp(20), dp(padBottom));
                    card.setBackground(roundedBackground(this.cardBackground, dp(20)));
                    return card;
                }

                private void showCardDialog(Dialog dialog, LinearLayout card) {
                    dialog.setContentView(card);
                    dialog.show();
                    Window window = dialog.getWindow();
                    if (window != null) {
                        window.setBackgroundDrawable(new ColorDrawable(0));
                        window.setLayout(Math.round(
                                getResources().getDisplayMetrics().widthPixels * 0.9f), -2);
                    }
                }

                private void addDialogDivider(LinearLayout parent) {
                    View divider = new View(this);
                    divider.setBackgroundColor(this.dividerColor);
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(1));
                    lp.leftMargin = dp(14);
                    lp.rightMargin = dp(14);
                    parent.addView(divider, lp);
                }

                private void addDialogRow(LinearLayout parent, String label, int labelColor,
                                          final Runnable action) {
                    LinearLayout row = new LinearLayout(this);
                    row.setOrientation(0);
                    row.setGravity(16);
                    row.setMinimumHeight(dp(52));
                    row.setPadding(dp(14), 0, dp(14), 0);
                    row.setClickable(true);
                    row.setFocusable(true);
                    TextView label2 = new TextView(this);
                    label2.setText(label);
                    label2.setTextColor(labelColor);
                    label2.setTextSize(15.0f);
                    row.addView(label2, new LinearLayout.LayoutParams(0, -2, 1.0f));
                    row.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            Haptics.play(view.getContext(), Haptics.TAP);
                            if (action != null) {
                                action.run();
                            }
                        }
                    });
                    parent.addView(row, new LinearLayout.LayoutParams(-1, -2));
                }

                private void addDialogButtons(LinearLayout parent, final Dialog dialog,
                                              String cancelText, String confirmText,
                                              int confirmColor, final ConfirmAction onConfirm) {
                    LinearLayout actions = new LinearLayout(this);
                    actions.setOrientation(0);
                    LinearLayout.LayoutParams actionsLp =
                            new LinearLayout.LayoutParams(-1, dp(44));
                    actionsLp.topMargin = dp(16);
                    parent.addView(actions, actionsLp);

                    Button cancel = new Button(this);
                    cancel.setText(cancelText);
                    cancel.setTextColor(this.secondaryText);
                    cancel.setTextSize(15.0f);
                    cancel.setAllCaps(false);
                    cancel.setStateListAnimator(null);
                    cancel.setBackground(roundedBackground(this.pageBackground, dp(22)));
                    cancel.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            dialog.dismiss();
                        }
                    });
                    actions.addView(cancel, new LinearLayout.LayoutParams(0, -1, 1.0f));

                    Button confirm = new Button(this);
                    confirm.setText(confirmText);
                    confirm.setTextColor(ThemeColor.onPrimary(confirmColor));
                    confirm.setTextSize(15.0f);
                    confirm.setAllCaps(false);
                    confirm.setStateListAnimator(null);
                    confirm.setBackground(roundedBackground(confirmColor, dp(22)));
                    confirm.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            if (onConfirm == null || onConfirm.onConfirm()) {
                                dialog.dismiss();
                            }
                        }
                    });
                    LinearLayout.LayoutParams confirmLp =
                            new LinearLayout.LayoutParams(0, -1, 1.0f);
                    confirmLp.leftMargin = dp(10);
                    actions.addView(confirm, confirmLp);
                }

                private TextView dialogAvatar(String name) {
                    TextView avatar = new TextView(this);
                    String initial = (name == null || name.isEmpty())
                            ? "账" : name.substring(0, 1);
                    avatar.setText(initial);
                    avatar.setTextColor(ThemeColor.onPrimary(this.brandColor));
                    avatar.setTextSize(17.0f);
                    avatar.setTypeface(null, 1);
                    avatar.setGravity(17);
                    GradientDrawable shape = new GradientDrawable();
                    shape.setShape(GradientDrawable.OVAL);
                    shape.setColor(this.brandColor);
                    avatar.setBackground(shape);
                    return avatar;
                }

                private int dangerColor() {
                    return this.darkMode ? Color.rgb(240, 122, 122) : Color.rgb(214, 58, 66);
                }

                private void showAccountsDialog() {
                    final Dialog dialog = newCardDialog();
                    LinearLayout root = newDialogCard(20, 16);

                    TextView title = new TextView(this);
                    title.setText("多账号");
                    title.setTextColor(this.primaryText);
                    title.setTextSize(19.0f);
                    title.setTypeface(null, 1);
                    root.addView(title, new LinearLayout.LayoutParams(-1, -2));

                    TextView hint = new TextView(this);
                    hint.setText("每个账号的登录状态互相独立。点一下切换，长按可改名或删除；切换后主界面会重新加载。");
                    hint.setTextColor(this.secondaryText);
                    hint.setTextSize(12.0f);
                    hint.setLineSpacing(dp(2), 1.0f);
                    LinearLayout.LayoutParams hintLp = new LinearLayout.LayoutParams(-1, -2);
                    hintLp.topMargin = dp(4);
                    hintLp.bottomMargin = dp(14);
                    root.addView(hint, hintLp);

                    java.util.List<AccountStore.Account> accounts = AccountStore.load(this);
                    LinearLayout list = new LinearLayout(this);
                    list.setOrientation(1);
                    list.setBackground(roundedBackground(this.pageBackground, dp(14)));
                    for (final AccountStore.Account a : accounts) {
                        boolean isCurrent = a.id.equals(effectiveAccountId());
                        TextView value = addInfoRow(list, a.name, isCurrent ? "当前" : "切换", true,
                                new View.OnClickListener() {
                                    @Override // android.view.View.OnClickListener
                                    public void onClick(View view) {
                                        if (a.id.equals(effectiveAccountId())) {
                                            Toast.makeText(SettingsActivity.this,
                                                    "「" + a.name + "」已经是当前账号",
                                                    Toast.LENGTH_SHORT).show();
                                            return;
                                        }
                                        switchAccount(a.id, a.name);
                                        dialog.dismiss();
                                    }
                                });
                        View row = (View) value.getParent();
                        if (row != null) {
                            /* 当前账号：名字与右侧状态都用主题色标出来，一眼能看出在用哪个 */
                            if (isCurrent) {
                                if (row instanceof LinearLayout
                                        && ((LinearLayout) row).getChildCount() > 0) {
                                    View label = ((LinearLayout) row).getChildAt(0);
                                    if (label instanceof TextView) {
                                        ((TextView) label).setTextColor(this.brandColor);
                                    }
                                }
                                value.setTextColor(this.brandColor);
                            }
                            row.setOnLongClickListener(new View.OnLongClickListener() {
                                @Override // android.view.View.OnLongClickListener
                                public boolean onLongClick(View view) {
                                    Haptics.play(SettingsActivity.this, Haptics.TAP);
                                    dialog.dismiss();
                                    showAccountActions(a);
                                    return true;
                                }
                            });
                        }
                    }
                    /* 账号多了也不会把弹窗撑出屏幕：超过 4 个就限高滚动 */
                    ScrollView listScroll = new ScrollView(this);
                    listScroll.setVerticalScrollBarEnabled(false);
                    listScroll.addView(list, new FrameLayout.LayoutParams(-1, -2));
                    root.addView(listScroll, new LinearLayout.LayoutParams(
                            -1, accounts.size() > 4 ? dp(298) : -2));

                    Button addButton = new Button(this);
                    addButton.setText("添加新账号");
                    addButton.setTextColor(ThemeColor.onPrimary(this.brandColor));
                    addButton.setTextSize(15.0f);
                    addButton.setAllCaps(false);
                    addButton.setBackground(roundedBackground(this.brandColor, dp(23)));
                    addButton.setStateListAnimator(null);
                    LinearLayout.LayoutParams addLp = new LinearLayout.LayoutParams(-1, dp(46));
                    addLp.topMargin = dp(14);
                    addButton.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            dialog.dismiss();
                            addAccount();
                        }
                    });
                    root.addView(addButton, addLp);

                    Button closeButton = new Button(this);
                    closeButton.setText("关闭");
                    closeButton.setTextColor(this.secondaryText);
                    closeButton.setTextSize(15.0f);
                    closeButton.setAllCaps(false);
                    closeButton.setBackground(roundedBackground(this.pageBackground, dp(23)));
                    closeButton.setStateListAnimator(null);
                    LinearLayout.LayoutParams closeLp = new LinearLayout.LayoutParams(-1, dp(46));
                    closeLp.topMargin = dp(8);
                    closeButton.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            dialog.dismiss();
                        }
                    });
                    root.addView(closeButton, closeLp);

                    showCardDialog(dialog, root);
                }

                private void switchAccount(String id, String name) {
                    java.util.List<AccountStore.Account> list = AccountStore.load(this);
                    /* 存的是真正在用的那个账号，连续切换也不会把 A 的 Cookie 写进 B */
                    AccountStore.capture(this, list, effectiveAccountId());
                    AccountStore.setCurrentId(this, id);
                    refreshAccountSummary();
                    AppLog.i("Account", "settings switch -> " + id);
                    Toast.makeText(this, "已切换到「" + name + "」，返回后自动重载",
                            Toast.LENGTH_LONG).show();
                }

                private void addAccount() {
                    java.util.List<AccountStore.Account> list = AccountStore.load(this);
                    AccountStore.capture(this, list, effectiveAccountId());
                    AccountStore.Account a = AccountStore.add(this, list, "账号 " + (list.size() + 1));
                    AccountStore.setCurrentId(this, a.id);
                    refreshAccountSummary();
                    AppLog.i("Account", "settings add -> " + a.id);
                    Toast.makeText(this, "已新建「" + a.name + "」，返回后自动重载，在页面里登录即可",
                            Toast.LENGTH_LONG).show();
                }

                /* 长按账号：应用内卡片，不再是系统列表弹窗 */
                private void showAccountActions(final AccountStore.Account a) {
                    final Dialog dialog = newCardDialog();
                    LinearLayout card = newDialogCard(18, 16);

                    LinearLayout header = new LinearLayout(this);
                    header.setOrientation(0);
                    header.setGravity(16);
                    header.addView(dialogAvatar(a.name),
                            new LinearLayout.LayoutParams(dp(44), dp(44)));

                    LinearLayout headText = new LinearLayout(this);
                    headText.setOrientation(1);
                    TextView nameView = new TextView(this);
                    nameView.setText(a.name);
                    nameView.setTextColor(this.primaryText);
                    nameView.setTextSize(16.0f);
                    nameView.setTypeface(null, 1);
                    nameView.setMaxLines(1);
                    nameView.setEllipsize(TextUtils.TruncateAt.END);
                    headText.addView(nameView, new LinearLayout.LayoutParams(-1, -2));

                    TextView subView = new TextView(this);
                    subView.setText(a.id.equals(effectiveAccountId())
                            ? "当前账号 · 选择要执行的操作" : "选择要执行的操作");
                    subView.setTextColor(this.secondaryText);
                    subView.setTextSize(12.0f);
                    LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(-1, -2);
                    subLp.topMargin = dp(3);
                    headText.addView(subView, subLp);

                    LinearLayout.LayoutParams headTextLp =
                            new LinearLayout.LayoutParams(0, -2, 1.0f);
                    headTextLp.leftMargin = dp(12);
                    header.addView(headText, headTextLp);
                    card.addView(header, new LinearLayout.LayoutParams(-1, -2));

                    LinearLayout group = new LinearLayout(this);
                    group.setOrientation(1);
                    group.setBackground(roundedBackground(this.pageBackground, dp(14)));
                    LinearLayout.LayoutParams groupLp = new LinearLayout.LayoutParams(-1, -2);
                    groupLp.topMargin = dp(16);
                    card.addView(group, groupLp);

                    addDialogRow(group, "重命名", this.primaryText, new Runnable() {
                        @Override // java.lang.Runnable
                        public void run() {
                            dialog.dismiss();
                            renameAccount(a);
                        }
                    });
                    addDialogDivider(group);
                    addDialogRow(group, "删除账号", dangerColor(), new Runnable() {
                        @Override // java.lang.Runnable
                        public void run() {
                            dialog.dismiss();
                            deleteAccount(a);
                        }
                    });

                    Button cancel = new Button(this);
                    cancel.setText("取消");
                    cancel.setTextColor(this.secondaryText);
                    cancel.setTextSize(15.0f);
                    cancel.setAllCaps(false);
                    cancel.setStateListAnimator(null);
                    cancel.setBackground(roundedBackground(this.pageBackground, dp(22)));
                    cancel.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            dialog.dismiss();
                        }
                    });
                    LinearLayout.LayoutParams cancelLp =
                            new LinearLayout.LayoutParams(-1, dp(44));
                    cancelLp.topMargin = dp(16);
                    card.addView(cancel, cancelLp);

                    showCardDialog(dialog, card);
                }

                private void renameAccount(final AccountStore.Account a) {
                    final Dialog dialog = newCardDialog();
                    LinearLayout card = newDialogCard(20, 16);

                    TextView title = new TextView(this);
                    title.setText("重命名账号");
                    title.setTextColor(this.primaryText);
                    title.setTextSize(18.0f);
                    title.setTypeface(null, 1);
                    card.addView(title, new LinearLayout.LayoutParams(-1, -2));

                    TextView hint = new TextView(this);
                    hint.setText("只改这台手机上的显示名称，不影响小红书账号本身");
                    hint.setTextColor(this.secondaryText);
                    hint.setTextSize(12.0f);
                    LinearLayout.LayoutParams hintLp = new LinearLayout.LayoutParams(-1, -2);
                    hintLp.topMargin = dp(4);
                    card.addView(hint, hintLp);

                    final EditText input = new EditText(this);
                    input.setText(a.name);
                    input.setSingleLine(true);
                    input.setSelection(a.name.length());
                    input.setTextColor(this.primaryText);
                    input.setHint("账号名称");
                    input.setHintTextColor(this.secondaryText);
                    input.setTextSize(15.0f);
                    input.setBackground(roundedBackground(this.pageBackground, dp(12)));
                    input.setPadding(dp(14), dp(12), dp(14), dp(12));
                    LinearLayout.LayoutParams inputLp = new LinearLayout.LayoutParams(-1, -2);
                    inputLp.topMargin = dp(14);
                    card.addView(input, inputLp);

                    addDialogButtons(card, dialog, "取消", "保存", this.brandColor,
                            new ConfirmAction() {
                                @Override // com.batared.SettingsActivity.ConfirmAction
                                public boolean onConfirm() {
                                    String name = input.getText().toString().trim();
                                    if (name.isEmpty()) {
                                        Toast.makeText(SettingsActivity.this, "名称不能为空",
                                                Toast.LENGTH_SHORT).show();
                                        return false;
                                    }
                                    AccountStore.rename(SettingsActivity.this,
                                            AccountStore.load(SettingsActivity.this), a.id, name);
                                    refreshAccountSummary();
                                    Toast.makeText(SettingsActivity.this, "已改名为「" + name + "」",
                                            Toast.LENGTH_SHORT).show();
                                    return true;
                                }
                            });

                    showCardDialog(dialog, card);
                }

                private void deleteAccount(final AccountStore.Account a) {
                    final boolean wasEffective = a.id.equals(effectiveAccountId());
                    final Dialog dialog = newCardDialog();
                    LinearLayout card = newDialogCard(20, 16);

                    TextView title = new TextView(this);
                    title.setText("删除账号");
                    title.setTextColor(this.primaryText);
                    title.setTextSize(18.0f);
                    title.setTypeface(null, 1);
                    card.addView(title, new LinearLayout.LayoutParams(-1, -2));

                    TextView message = new TextView(this);
                    message.setText("删除「" + a.name + "」后，它的 Cookie 和登录状态会一起清除，无法恢复。");
                    message.setTextColor(this.secondaryText);
                    message.setTextSize(13.5f);
                    message.setLineSpacing(dp(3), 1.0f);
                    LinearLayout.LayoutParams messageLp = new LinearLayout.LayoutParams(-1, -2);
                    messageLp.topMargin = dp(8);
                    card.addView(message, messageLp);

                    addDialogButtons(card, dialog, "取消", "删除", dangerColor(),
                            new ConfirmAction() {
                                @Override // com.batared.SettingsActivity.ConfirmAction
                                public boolean onConfirm() {
                                    AccountStore.remove(SettingsActivity.this,
                                            AccountStore.load(SettingsActivity.this), a.id);
                                    java.util.List<AccountStore.Account> list =
                                            AccountStore.load(SettingsActivity.this);
                                    if (list.isEmpty()) {
                                        AccountStore.Account first = AccountStore.add(
                                                SettingsActivity.this, list, "账号 1");
                                        AccountStore.setCurrentId(SettingsActivity.this, first.id);
                                        /* 清空 applied，回到主界面强制按新账号重载 */
                                        AccountStore.setAppliedId(SettingsActivity.this, "");
                                    } else if (wasEffective || a.id.equals(
                                            AccountStore.getCurrentId(SettingsActivity.this))) {
                                        AccountStore.setCurrentId(SettingsActivity.this, list.get(0).id);
                                    }
                                    refreshAccountSummary();
                                    Toast.makeText(SettingsActivity.this, "已删除「" + a.name + "」",
                                            Toast.LENGTH_SHORT).show();
                                    return true;
                                }
                            });

                    showCardDialog(dialog, card);
                }

                /* JADX INFO: Access modifiers changed from: private */
/* 671 */       public void showFloatingBallSettingsDialog() {
/* 672 */           final Dialog dialog = new Dialog(this);
/* 673 */           dialog.requestWindowFeature(1);
/* 674 */           dialog.setCancelable(true);
/* 675 */           dialog.setCanceledOnTouchOutside(true);
/* 677 */           LinearLayout linearLayout = new LinearLayout(this);
/* 678 */           linearLayout.setOrientation(1);
/* 679 */           linearLayout.setPadding(dp(20), dp(20), dp(20), dp(16));
/* 679 */           linearLayout.setBackground(roundedBackground(this.pageBackground, dp(20)));
/* 682 */           TextView textView = new TextView(this);
/* 683 */           textView.setText("悬浮球设置");
/* 684 */           textView.setTextColor(this.primaryText);
/* 685 */           textView.setTextSize(19.0f);
/* 673 */           textView.setTypeface(null, 1);
/* 687 */           linearLayout.addView(textView, new LinearLayout.LayoutParams(-1, -2));
/* 691 */           TextView textView2 = new TextView(this);
/* 692 */           textView2.setText("三个悬浮球各自开关；默认都可拖动、点击都有反馈");
/* 693 */           textView2.setTextColor(this.secondaryText);
/* 694 */           textView2.setTextSize(12.0f);
/* 695 */           LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
/* 699 */           layoutParams.topMargin = dp(4);
/* 700 */           layoutParams.bottomMargin = dp(12);
/* 701 */           linearLayout.addView(textView2, layoutParams);
/* 703 */           LinearLayout linearLayout2 = new LinearLayout(this);
/* 704 */           linearLayout2.setOrientation(1);
/* 705 */           linearLayout2.setBackground(roundedBackground(this.cardBackground, dp(14)));
/* 707 */           addSwitchRow(linearLayout2, "显示下载悬浮球", "默认关闭；开启后进入笔记页显示", AppSettings.isFloatingBallEnabled(this), new CompoundButton.OnCheckedChangeListener() { // from class: com.batared.SettingsActivity.11
                        @Override // android.widget.CompoundButton.OnCheckedChangeListener
/* 715 */               public void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                            String str;
/* 716 */                   AppSettings.setFloatingBallEnabled(SettingsActivity.this, z);
/* 718 */                   SettingsActivity settingsActivity = SettingsActivity.this;
/* 720 */                   if (z) {
/* 721 */                       str = "已开启，进入笔记页后显示";
                            } else {
/* 722 */                       str = "已关闭下载悬浮球\n可点击设置悬浮球或长按底栏「主页」进入设置";
                            }
/* 724 */                   Toast.makeText(settingsActivity, str, !z ? 1 : 0).show();
                        }
                    });
/* 740 */           addSwitchRow(linearLayout2, "显示设置悬浮球", "2.2.0 起默认关闭；设置入口在网页右上角菜单", AppSettings.isSettingsBallEnabled(this), new CompoundButton.OnCheckedChangeListener() { // from class: com.batared.SettingsActivity.13
                        @Override // android.widget.CompoundButton.OnCheckedChangeListener
/* 748 */               public void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                            String str;
/* 749 */                   AppSettings.setSettingsBallEnabled(SettingsActivity.this, z);
/* 751 */                   SettingsActivity settingsActivity = SettingsActivity.this;
/* 753 */                   if (z) {
/* 754 */                       str = "已显示设置悬浮球";
                            } else {
/* 755 */                       str = "已关闭设置悬浮球\n网页右上角菜单可进入设置";
                            }
/* 757 */                   Toast.makeText(settingsActivity, str, !z ? 1 : 0).show();
                        }
                    });
                    /* 2.0.17：通知球独立开关，不受下载球 / 设置球开关影响 */
                    addSwitchRow(linearLayout2, "显示消息通知球",
                            "消息页右下角的通知球，与其它悬浮球互不影响",
                            AppSettings.isNotificationBallEnabled(this),
                            new CompoundButton.OnCheckedChangeListener() {
                                @Override // android.widget.CompoundButton.OnCheckedChangeListener
                                public void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                                    AppSettings.setNotificationBallEnabled(SettingsActivity.this, z);
                                    Toast.makeText(SettingsActivity.this,
                                            z ? "已显示消息通知球" : "已关闭消息通知球",
                                            Toast.LENGTH_SHORT).show();
                                }
                            });
                    /* 2.3.1：首页单手握持跟随刷新悬浮球，与 PiliPlusPlus 一致 */
                    addSwitchRow(linearLayout2, "单手握持刷新悬浮球",
                            "首页按握姿贴边显示 0.8cm 刷新球，连滑 3 次定位",
                            AppSettings.isGripRefreshBallEnabled(this),
                            new CompoundButton.OnCheckedChangeListener() {
                                @Override // android.widget.CompoundButton.OnCheckedChangeListener
                                public void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                                    AppSettings.setGripRefreshBallEnabled(SettingsActivity.this, z);
                                    Toast.makeText(SettingsActivity.this,
                                            z ? "已开启握姿刷新球" : "已关闭握姿刷新球",
                                            Toast.LENGTH_SHORT).show();
                                }
                            });
/* 773 */                    /* 2.1.7：长按设置球跳哪儿，默认笔记工具，可改成多账号 */
                    this.ballLongPressSummaryView = addInfoRow(linearLayout2,
                            "长按设置球打开", ballLongPressName(), true,
                            new View.OnClickListener() {
                                @Override // android.view.View.OnClickListener
                                public void onClick(View view) {
                                    SettingsActivity.this.showBallLongPressDialog();
                                }
                            });
           linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(-1, -2));
/* 777 */           Button button = new Button(this);
/* 778 */           button.setText("关闭");
/* 779 */           button.setTextColor(-1);
/* 780 */           button.setTextSize(15.0f);
/* 781 */           button.setAllCaps(false);
/* 782 */           button.setBackground(roundedBackground(this.brandColor, dp(23)));
/* 783 */           button.setStateListAnimator(null);
/* 784 */           LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, dp(46));
/* 787 */           layoutParams2.topMargin = dp(12);
/* 788 */           button.setOnClickListener(new View.OnClickListener() { // from class: com.batared.SettingsActivity.15
                        @Override // android.view.View.OnClickListener
/* 790 */               public void onClick(View view) {
/* 791 */                   dialog.dismiss();
                        }
                    });
/* 794 */           linearLayout.addView(button, layoutParams2);
/* 796 */           dialog.setContentView(linearLayout);
/* 797 */           dialog.show();
/* 798 */           Window window = dialog.getWindow();
/* 799 */           if (window != null) {
/* 800 */               window.setBackgroundDrawable(new ColorDrawable(0));
/* 801 */               window.setLayout(Math.round(getResources().getDisplayMetrics().widthPixels * 0.9f), -2);
                    }
                }

                /* JADX INFO: Access modifiers changed from: private */
                /* 1.6.11 底栏设置：直播 / 点点 / 消息 可关闭、可排序（首页与主页固定） */
                private java.util.List<String> parseBottomBarOrder(String config) {
                    java.util.ArrayList<String> order = new java.util.ArrayList<>();
                    for (String token : config.split(",")) {
                        String[] parts = token.split(":");
                        if (parts.length == 2) {
                            order.add(parts[0]);
                        }
                    }
                    return order;
                }

                private java.util.Map<String, Boolean> parseBottomBarFlags(String config) {
                    java.util.HashMap<String, Boolean> flags = new java.util.HashMap<>();
                    for (String token : config.split(",")) {
                        String[] parts = token.split(":");
                        if (parts.length == 2) {
                            flags.put(parts[0], Boolean.valueOf("1".equals(parts[1])));
                        }
                    }
                    return flags;
                }

                private String bottomBarTabLabel(String key) {
                    if (AppSettings.TAB_LIVE.equals(key)) {
                        return "直播";
                    }
                    if (AppSettings.TAB_PUBLISH.equals(key)) {
                        return "点点";
                    }
                    if (AppSettings.TAB_MESSAGES.equals(key)) {
                        return "消息";
                    }
                    return key;
                }

                private String bottomBarSummary() {
                    String config = AppSettings.getBottomBarConfig(this);
                    java.util.List<String> order = parseBottomBarOrder(config);
                    java.util.Map<String, Boolean> flags = parseBottomBarFlags(config);
                    StringBuilder builder = new StringBuilder();
                    for (String key : order) {
                        Boolean enabled = flags.get(key);
                        if (enabled != null && enabled.booleanValue()) {
                            if (builder.length() > 0) {
                                builder.append(" · ");
                            }
                            builder.append(bottomBarTabLabel(key));
                        }
                    }
                    return builder.length() == 0 ? "仅首页与主页" : builder.toString();
                }

                private void saveBottomBarConfig(java.util.List<String> order,
                        java.util.Map<String, Boolean> flags) {
                    StringBuilder builder = new StringBuilder();
                    for (String key : order) {
                        if (builder.length() > 0) {
                            builder.append(',');
                        }
                        Boolean enabled = flags.get(key);
                        builder.append(key).append(':')
                                .append(enabled != null && enabled.booleanValue() ? '1' : '0');
                    }
                    AppSettings.setBottomBarConfig(this, builder.toString());
                    if (this.bottomBarSummaryView != null) {
                        this.bottomBarSummaryView.setText(bottomBarSummary());
                    }
                }

                private TextView createArrowButton(String symbol, boolean enabled) {
                    TextView textView = new TextView(this);
                    textView.setText(symbol);
                    textView.setTextSize(15.0f);
                    textView.setGravity(17);
                    textView.setTextColor(this.primaryText);
                    textView.setAlpha(enabled ? 1.0f : 0.3f);
                    textView.setClickable(enabled);
                    textView.setFocusable(enabled);
                    textView.setBackground(roundedBackground(
                            this.darkMode ? Color.rgb(48, 48, 48) : Color.rgb(238, 238, 238), dp(9)));
                    return textView;
                }

                private void renderBottomBarRows(final LinearLayout container,
                        final java.util.List<String> order,
                        final java.util.Map<String, Boolean> flags) {
                    container.removeAllViews();
                    for (int i = 0; i < order.size(); i++) {
                        final int index = i;
                        final String key = order.get(i);
                        if (container.getChildCount() > 0) {
                            View divider = new View(this);
                            divider.setBackgroundColor(this.dividerColor);
                            LinearLayout.LayoutParams dividerParams =
                                    new LinearLayout.LayoutParams(-1, dp(1));
                            dividerParams.leftMargin = dp(16);
                            dividerParams.rightMargin = dp(16);
                            container.addView(divider, dividerParams);
                        }
                        LinearLayout row = new LinearLayout(this);
                        row.setOrientation(0);
                        row.setGravity(16);
                        row.setMinimumHeight(dp(56));
                        row.setPadding(dp(16), dp(4), dp(10), dp(4));

                        TextView label = new TextView(this);
                        label.setText(bottomBarTabLabel(key));
                        label.setTextColor(this.primaryText);
                        label.setTextSize(15.0f);
                        row.addView(label, new LinearLayout.LayoutParams(0, -2, 1.0f));

                        TextView up = createArrowButton("↑", index > 0);
                        up.setContentDescription(bottomBarTabLabel(key) + " 上移");
                        LinearLayout.LayoutParams upParams =
                                new LinearLayout.LayoutParams(dp(30), dp(30));
                        upParams.rightMargin = dp(6);
                        up.setOnClickListener(new View.OnClickListener() {
                            @Override // android.view.View.OnClickListener
                            public void onClick(View view) {
                                if (index <= 0) {
                                    return;
                                }
                                java.util.Collections.swap(order, index, index - 1);
                                saveBottomBarConfig(order, flags);
                                renderBottomBarRows(container, order, flags);
                            }
                        });
                        row.addView(up, upParams);

                        TextView down = createArrowButton("↓", index < order.size() - 1);
                        down.setContentDescription(bottomBarTabLabel(key) + " 下移");
                        LinearLayout.LayoutParams downParams =
                                new LinearLayout.LayoutParams(dp(30), dp(30));
                        downParams.rightMargin = dp(10);
                        down.setOnClickListener(new View.OnClickListener() {
                            @Override // android.view.View.OnClickListener
                            public void onClick(View view) {
                                if (index >= order.size() - 1) {
                                    return;
                                }
                                java.util.Collections.swap(order, index, index + 1);
                                saveBottomBarConfig(order, flags);
                                renderBottomBarRows(container, order, flags);
                            }
                        });
                        row.addView(down, downParams);

                        Switch switchView = new Switch(this);
                        Boolean enabled = flags.get(key);
                        switchView.setChecked(enabled == null || enabled.booleanValue());
                        int[][] states = {new int[]{android.R.attr.state_checked}, new int[0]};
                        switchView.setThumbTintList(new ColorStateList(states,
                                new int[]{this.brandColor, Color.rgb(185, 185, 185)}));
                        switchView.setTrackTintList(new ColorStateList(states,
                                new int[]{ThemeColor.withAlpha(this.brandColor, 80), Color.argb(55, 140, 140, 140)}));
                        switchView.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                            @Override // android.widget.CompoundButton.OnCheckedChangeListener
                            public void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                                flags.put(key, Boolean.valueOf(z));
                                saveBottomBarConfig(order, flags);
                            }
                        });
                        row.addView(switchView, new LinearLayout.LayoutParams(-2, -2));

                        container.addView(row, new LinearLayout.LayoutParams(-1, -2));
                    }
                }

                /**
                 * 2.0.5：自定义主题色。三条滑杆调 RGB，右侧色号可直接输入或粘贴（#RRGGBB）。
                 * 「应用」按钮实时用当前颜色填充，还没点下去就能看到最终效果。
                 */
                public void showCustomColorDialog() {
                    final Dialog dialog = new Dialog(this);
                    dialog.requestWindowFeature(1);
                    dialog.setCancelable(true);
                    dialog.setCanceledOnTouchOutside(true);

                    final int start = this.brandColor;
                    final int[] rgb = {Color.red(start), Color.green(start), Color.blue(start)};
                    /* 滑杆 / 色号互相回写时用它挡回环，避免「改 A 触发 B 又改 A」死循环 */
                    final boolean[] syncing = {false};
                    final Runnable[] refresh = new Runnable[1];

                    LinearLayout card = new LinearLayout(this);
                    card.setOrientation(1);
                    card.setPadding(dp(20), dp(20), dp(20), dp(12));
                    card.setBackground(roundedBackground(this.cardBackground, dp(20)));

                    TextView title = new TextView(this);
                    title.setText("自定义颜色");
                    title.setTextColor(this.primaryText);
                    title.setTextSize(19.0f);
                    title.setTypeface(null, 1);
                    card.addView(title, new LinearLayout.LayoutParams(-1, -2));

                    TextView hint = new TextView(this);
                    hint.setText("拖滑杆调 RGB，也可以直接改右侧色号（#RRGGBB）。"
                            + "应用后底栏、设置页、悬浮球一起换。");
                    hint.setTextColor(this.secondaryText);
                    hint.setTextSize(12.0f);
                    hint.setLineSpacing(dp(2), 1.0f);
                    LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(-1, -2);
                    hintParams.topMargin = dp(6);
                    hintParams.bottomMargin = dp(14);
                    card.addView(hint, hintParams);

                    /* 预览色块 + 色号输入 */
                    LinearLayout previewRow = new LinearLayout(this);
                    previewRow.setOrientation(0);
                    previewRow.setGravity(16);

                    final TextView swatch = new TextView(this);
                    previewRow.addView(swatch, new LinearLayout.LayoutParams(dp(56), dp(56)));

                    final EditText hexInput = new EditText(this);
                    hexInput.setText(ThemeColor.toHex(start));
                    hexInput.setSingleLine(true);
                    hexInput.setGravity(Gravity.CENTER);
                    hexInput.setTypeface(Typeface.MONOSPACE);
                    hexInput.setTextSize(16.0f);
                    hexInput.setTextColor(this.primaryText);
                    hexInput.setHint("#RRGGBB");
                    hexInput.setHintTextColor(this.secondaryText);
                    hexInput.setInputType(InputType.TYPE_CLASS_TEXT
                            | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
                            | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
                    hexInput.setFilters(new InputFilter[]{new InputFilter.LengthFilter(7)});
                    hexInput.setBackground(roundedBackground(
                            ThemeColor.withAlpha(this.brandColor, 22), dp(10)));
                    hexInput.setPadding(dp(12), dp(8), dp(12), dp(8));
                    LinearLayout.LayoutParams hexParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
                    hexParams.leftMargin = dp(14);
                    previewRow.addView(hexInput, hexParams);
                    LinearLayout.LayoutParams previewParams =
                            new LinearLayout.LayoutParams(-1, -2);
                    previewParams.bottomMargin = dp(8);
                    card.addView(previewRow, previewParams);

                    final SeekBar[] bars = new SeekBar[3];
                    final TextView[] values = new TextView[3];
                    final int[] channelColors = {
                            Color.rgb(229, 57, 53), Color.rgb(67, 160, 71), Color.rgb(30, 136, 229)
                    };
                    final String[] labels = {"R", "G", "B"};

                    for (int i = 0; i < 3; i++) {
                        LinearLayout row = new LinearLayout(this);
                        row.setOrientation(0);
                        row.setGravity(16);

                        TextView label = new TextView(this);
                        label.setText(labels[i]);
                        label.setTextColor(channelColors[i]);
                        label.setTextSize(13.0f);
                        label.setTypeface(null, 1);
                        label.setGravity(Gravity.CENTER);
                        row.addView(label, new LinearLayout.LayoutParams(dp(20), -2));

                        SeekBar bar = new SeekBar(this);
                        bar.setMax(255);
                        bar.setProgress(rgb[i]);
                        /* 轨道和滑块用对应通道的颜色，拖的时候一眼看出在调哪条 */
                        ColorStateList tint = ColorStateList.valueOf(channelColors[i]);
                        bar.setProgressTintList(tint);
                        bar.setThumbTintList(tint);
                        row.addView(bar, new LinearLayout.LayoutParams(0, -2, 1.0f));

                        TextView value = new TextView(this);
                        value.setText(String.valueOf(rgb[i]));
                        value.setTextColor(this.secondaryText);
                        value.setTextSize(12.0f);
                        value.setTypeface(Typeface.MONOSPACE);
                        value.setGravity(Gravity.END);
                        value.setMinWidth(dp(32));
                        row.addView(value, new LinearLayout.LayoutParams(-2, -2));

                        card.addView(row, new LinearLayout.LayoutParams(-1, -2));
                        bars[i] = bar;
                        values[i] = value;

                        final int index = i;
                        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                            @Override // android.widget.SeekBar.OnSeekBarChangeListener
                            public void onProgressChanged(SeekBar seekBar, int progress,
                                                          boolean fromUser) {
                                if (syncing[0]) {
                                    return;
                                }
                                rgb[index] = progress;
                                syncing[0] = true;
                                String hex = ThemeColor.toHex(
                                        Color.rgb(rgb[0], rgb[1], rgb[2]));
                                hexInput.setText(hex);
                                hexInput.setSelection(hex.length());
                                syncing[0] = false;
                                refresh[0].run();
                            }

                            @Override // android.widget.SeekBar.OnSeekBarChangeListener
                            public void onStartTrackingTouch(SeekBar seekBar) {
                            }

                            @Override // android.widget.SeekBar.OnSeekBarChangeListener
                            public void onStopTrackingTouch(SeekBar seekBar) {
                            }
                        });
                    }

                    /* 取消 / 应用 */
                    LinearLayout buttonRow = new LinearLayout(this);
                    buttonRow.setOrientation(0);
                    buttonRow.setGravity(Gravity.CENTER_VERTICAL);
                    LinearLayout.LayoutParams buttonRowParams =
                            new LinearLayout.LayoutParams(-1, -2);
                    buttonRowParams.topMargin = dp(18);

                    TextView cancel = new TextView(this);
                    cancel.setText("取消");
                    cancel.setTextColor(this.secondaryText);
                    cancel.setTextSize(15.0f);
                    cancel.setGravity(Gravity.CENTER);
                    cancel.setPadding(dp(16), dp(12), dp(16), dp(12));
                    cancel.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            dialog.dismiss();
                            /* 面板里先点了预设色、又来这里点取消：颜色其实已经写进去了，
                               页面配色还是旧的，补一次重建（没换过色就不动，保住滚动位置） */
                            if (SettingsActivity.this.brandColor != brandColorAtBuild) {
                                rebuildPage();
                            }
                        }
                    });
                    buttonRow.addView(cancel, new LinearLayout.LayoutParams(0, -2, 1.0f));

                    final TextView apply = new TextView(this);
                    apply.setText("应用");
                    apply.setTextSize(15.0f);
                    apply.setTypeface(null, 1);
                    apply.setGravity(Gravity.CENTER);
                    apply.setPadding(dp(16), dp(12), dp(16), dp(12));
                    apply.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            int picked = Color.rgb(rgb[0], rgb[1], rgb[2]);
                            dialog.dismiss();
                            if (picked == SettingsActivity.this.brandColor) {
                                return;
                            }
                            ThemeColor.setPrimary(SettingsActivity.this, picked);
                            recreate();
                        }
                    });
                    buttonRow.addView(apply, new LinearLayout.LayoutParams(0, -2, 1.0f));
                    card.addView(buttonRow, buttonRowParams);

                    refresh[0] = new Runnable() {
                        @Override // java.lang.Runnable
                        public void run() {
                            int current = Color.rgb(rgb[0], rgb[1], rgb[2]);
                            GradientDrawable shape = new GradientDrawable();
                            shape.setShape(GradientDrawable.OVAL);
                            shape.setColor(current);
                            shape.setStroke(dp(2), Color.argb(38, 0, 0, 0));
                            swatch.setBackground(shape);
                            for (int i = 0; i < 3; i++) {
                                values[i].setText(String.valueOf(rgb[i]));
                            }
                            apply.setBackground(roundedBackground(current, dp(22)));
                            apply.setTextColor(ThemeColor.onPrimary(current));
                        }
                    };
                    refresh[0].run();

                    hexInput.addTextChangedListener(new TextWatcher() {
                        @Override // android.text.TextWatcher
                        public void beforeTextChanged(CharSequence s, int start1, int count, int after) {
                        }

                        @Override // android.text.TextWatcher
                        public void onTextChanged(CharSequence s, int start1, int before, int count) {
                        }

                        @Override // android.text.TextWatcher
                        public void afterTextChanged(Editable editable) {
                            if (syncing[0]) {
                                return;
                            }
                            int parsed = parseHexColor(editable.toString());
                            if (parsed < 0) {
                                return;
                            }
                            rgb[0] = Color.red(parsed);
                            rgb[1] = Color.green(parsed);
                            rgb[2] = Color.blue(parsed);
                            syncing[0] = true;
                            bars[0].setProgress(rgb[0]);
                            bars[1].setProgress(rgb[1]);
                            bars[2].setProgress(rgb[2]);
                            syncing[0] = false;
                            refresh[0].run();
                        }
                    });

                    dialog.setContentView(card);
                    dialog.show();
                    Window window = dialog.getWindow();
                    if (window != null) {
                        window.setBackgroundDrawable(new ColorDrawable(0));
                        window.setLayout(Math.round(getResources().getDisplayMetrics().widthPixels * 0.88f), -2);
                    }
                }

                /* "#1E9BD7" / "1e9bd7" 都认；不是 6 位十六进制就返回 -1，让调用方保持原值 */
                private int parseHexColor(String raw) {
                    if (raw == null) {
                        return -1;
                    }
                    String text = raw.trim();
                    if (text.startsWith("#")) {
                        text = text.substring(1);
                    }
                    if (text.length() != 6) {
                        return -1;
                    }
                    try {
                        return 0xFF000000 | Integer.parseInt(text, 16);
                    } catch (NumberFormatException e) {
                        return -1;
                    }
                }

                public void showBottomBarSettingsDialog() {
                    final Dialog dialog = new Dialog(this);
                    dialog.requestWindowFeature(1);
                    dialog.setCancelable(true);
                    dialog.setCanceledOnTouchOutside(true);

                    LinearLayout rootLayout = new LinearLayout(this);
                    rootLayout.setOrientation(1);
                    rootLayout.setPadding(dp(20), dp(20), dp(20), dp(16));
                    rootLayout.setBackground(roundedBackground(this.pageBackground, dp(20)));

                    TextView title = new TextView(this);
                    title.setText("底栏设置");
                    title.setTextColor(this.primaryText);
                    title.setTextSize(19.0f);
                    title.setTypeface(null, 1);
                    rootLayout.addView(title, new LinearLayout.LayoutParams(-1, -2));

                    TextView hint = new TextView(this);
                    hint.setText("首页和主页固定显示；直播、点点、消息可以关闭，也可以用箭头调整左右顺序。");
                    hint.setTextColor(this.secondaryText);
                    hint.setTextSize(12.0f);
                    hint.setLineSpacing(dp(2), 1.0f);
                    LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(-1, -2);
                    hintParams.topMargin = dp(6);
                    hintParams.bottomMargin = dp(12);
                    rootLayout.addView(hint, hintParams);

                    final LinearLayout list = new LinearLayout(this);
                    list.setOrientation(1);
                    list.setBackground(roundedBackground(this.cardBackground, dp(14)));
                    final java.util.List<String> order =
                            parseBottomBarOrder(AppSettings.getBottomBarConfig(this));
                    final java.util.Map<String, Boolean> flags =
                            parseBottomBarFlags(AppSettings.getBottomBarConfig(this));
                    renderBottomBarRows(list, order, flags);
                    rootLayout.addView(list, new LinearLayout.LayoutParams(-1, -2));

                    TextView reset = new TextView(this);
                    reset.setText("恢复默认（直播 · 点点 · 消息）");
                    reset.setTextColor(this.brandColor);
                    reset.setTextSize(13.0f);
                    reset.setGravity(17);
                    reset.setPadding(0, dp(14), 0, dp(4));
                    reset.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            AppSettings.setBottomBarConfig(SettingsActivity.this,
                                    AppSettings.DEFAULT_BOTTOM_BAR_CONFIG);
                            String fresh = AppSettings.getBottomBarConfig(SettingsActivity.this);
                            order.clear();
                            order.addAll(parseBottomBarOrder(fresh));
                            flags.clear();
                            flags.putAll(parseBottomBarFlags(fresh));
                            renderBottomBarRows(list, order, flags);
                            if (bottomBarSummaryView != null) {
                                bottomBarSummaryView.setText(bottomBarSummary());
                            }
                        }
                    });
                    rootLayout.addView(reset, new LinearLayout.LayoutParams(-1, -2));

                    Button button = new Button(this);
                    button.setText("完成");
                    button.setTextColor(-1);
                    button.setTextSize(15.0f);
                    button.setAllCaps(false);
                    button.setBackground(roundedBackground(this.brandColor, dp(23)));
                    button.setStateListAnimator(null);
                    LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(-1, dp(46));
                    buttonParams.topMargin = dp(12);
                    button.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            dialog.dismiss();
                        }
                    });
                    rootLayout.addView(button, buttonParams);

                    dialog.setContentView(rootLayout);
                    dialog.show();
                    Window window = dialog.getWindow();
                    if (window != null) {
                        window.setBackgroundDrawable(new ColorDrawable(0));
                        window.setLayout(Math.round(getResources().getDisplayMetrics().widthPixels * 0.9f), -2);
                    }
                }

                /* JADX INFO: Access modifiers changed from: private */
/* 807 */       public void showAgreementDialog() {
/* 808 */           final Dialog dialog = new Dialog(this);
/* 809 */           dialog.requestWindowFeature(1);
/* 810 */           dialog.setCancelable(true);
/* 811 */           dialog.setCanceledOnTouchOutside(true);
/* 813 */           LinearLayout linearLayout = new LinearLayout(this);
/* 814 */           linearLayout.setOrientation(1);
/* 815 */           linearLayout.setPadding(dp(20), dp(20), dp(20), dp(18));
/* 815 */           linearLayout.setBackground(roundedBackground(this.cardBackground, dp(20)));
/* 818 */           TextView textView = new TextView(this);
/* 819 */           textView.setText(R.string.agreement_title);
/* 820 */           textView.setTextColor(this.primaryText);
/* 821 */           textView.setTextSize(19.0f);
/* 809 */           textView.setTypeface(null, 1);
/* 823 */           linearLayout.addView(textView, new LinearLayout.LayoutParams(-1, -2));
/* 827 */           ScrollView scrollView = new ScrollView(this);
/* 828 */           scrollView.setVerticalScrollBarEnabled(false);
/* 829 */           TextView textView2 = new TextView(this);
/* 830 */           textView2.setText(R.string.agreement_text);
/* 831 */           textView2.setTextColor(this.secondaryText);
/* 832 */           textView2.setTextSize(14.0f);
/* 833 */           textView2.setLineSpacing(dp(4), 1.0f);
/* 828 */           textView2.setPadding(0, dp(14), 0, dp(10));
/* 835 */           scrollView.addView(textView2, new FrameLayout.LayoutParams(-1, -2));
/* 838 */           linearLayout.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
/* 841 */           TextView textView3 = new TextView(this);
/* 842 */           textView3.setText("查看《Batared 用户许可协议（EULA）》");
/* 843 */           textView3.setTextColor(this.brandColor);
/* 844 */           textView3.setTextSize(13.0f);
/* 845 */           textView3.setGravity(17);
/* 846 */           textView3.setTypeface(null, 1);
/* 828 */           textView3.setPadding(0, dp(6), 0, dp(8));
/* 848 */           textView3.setOnClickListener(new View.OnClickListener() { // from class: com.batared.SettingsActivity.16
                        @Override // android.view.View.OnClickListener
/* 850 */               public void onClick(View view) {
/* 851 */                   EulaDialog.show(SettingsActivity.this, SettingsActivity.this.cardBackground, SettingsActivity.this.primaryText, SettingsActivity.this.secondaryText);
                        }
                    });
/* 858 */           linearLayout.addView(textView3, new LinearLayout.LayoutParams(-1, -2));
/* 862 */           Button button = new Button(this);
/* 863 */           button.setText("关闭");
/* 864 */           button.setTextColor(-1);
/* 865 */           button.setTextSize(15.0f);
/* 866 */           button.setAllCaps(false);
/* 867 */           button.setBackground(roundedBackground(this.brandColor, dp(23)));
/* 868 */           button.setStateListAnimator(null);
/* 869 */           button.setOnClickListener(new View.OnClickListener() { // from class: com.batared.SettingsActivity.17
                        @Override // android.view.View.OnClickListener
/* 871 */               public void onClick(View view) {
/* 872 */                   dialog.dismiss();
                        }
                    });
/* 875 */           linearLayout.addView(button, new LinearLayout.LayoutParams(-1, dp(46)));
/* 878 */           dialog.setContentView(linearLayout);
/* 879 */           dialog.show();
/* 880 */           Window window = dialog.getWindow();
/* 881 */           if (window != null) {
/* 882 */               window.setBackgroundDrawable(new ColorDrawable(0));
/* 883 */               window.setLayout(Math.round(getResources().getDisplayMetrics().widthPixels * 0.9f), Math.round(getResources().getDisplayMetrics().heightPixels * 0.72f));
                    }
                }

                /* JADX INFO: Access modifiers changed from: private */
/* 889 */       public void showCoffeeDialog() {
/* 890 */           final Dialog dialog = new Dialog(this);
/* 891 */           dialog.requestWindowFeature(1);
/* 892 */           dialog.setCancelable(true);
/* 893 */           dialog.setCanceledOnTouchOutside(true);
/* 895 */           LinearLayout linearLayout = new LinearLayout(this);
/* 896 */           linearLayout.setOrientation(1);
/* 897 */           linearLayout.setPadding(dp(20), dp(20), dp(20), dp(16));
/* 897 */           linearLayout.setBackground(roundedBackground(this.cardBackground, dp(20)));
/* 900 */           TextView textView = new TextView(this);
/* 901 */           textView.setText("请作者喝杯咖啡");
/* 902 */           textView.setTextColor(this.primaryText);
/* 903 */           textView.setTextSize(19.0f);
/* 891 */           textView.setTypeface(null, 1);
/* 905 */           linearLayout.addView(textView, new LinearLayout.LayoutParams(-1, -2));
/* 909 */           TextView textView2 = new TextView(this);
/* 910 */           textView2.setText("如果 Batared 对你有帮助，可以请作者喝杯咖啡。\n感谢你的支持。");
/* 912 */           textView2.setTextColor(this.secondaryText);
/* 913 */           textView2.setTextSize(13.0f);
/* 914 */           textView2.setLineSpacing(dp(3), 1.0f);
/* 915 */           LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
/* 918 */           layoutParams.topMargin = dp(8);
/* 919 */           layoutParams.bottomMargin = dp(14);
/* 920 */           linearLayout.addView(textView2, layoutParams);
/* 922 */           Button buttonCreatePaymentButton = createPaymentButton("微信支付", Color.rgb(7, 193, 96));
/* 923 */           buttonCreatePaymentButton.setOnClickListener(new View.OnClickListener() { // from class: com.batared.SettingsActivity.18
                        @Override // android.view.View.OnClickListener
/* 925 */               public void onClick(View view) {
/* 926 */                   dialog.dismiss();
/* 47 */                    SettingsActivity.this.openWechatPay();
                        }
                    });
/* 930 */           linearLayout.addView(buttonCreatePaymentButton, new LinearLayout.LayoutParams(-1, dp(48)));
/* 933 */           Button buttonCreatePaymentButton2 = createPaymentButton("支付宝", Color.rgb(22, 119, 255));
/* 934 */           LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, dp(48));
/* 936 */           layoutParams2.topMargin = dp(10);
/* 937 */           buttonCreatePaymentButton2.setOnClickListener(new View.OnClickListener() { // from class: com.batared.SettingsActivity.19
                        @Override // android.view.View.OnClickListener
/* 939 */               public void onClick(View view) {
/* 940 */                   dialog.dismiss();
/* 47 */                    SettingsActivity.this.openAlipay();
                        }
                    });
/* 944 */           linearLayout.addView(buttonCreatePaymentButton2, layoutParams2);
/* 946 */           TextView textView3 = new TextView(this);
/* 947 */           textView3.setText("取消");
/* 948 */           textView3.setTextColor(this.secondaryText);
/* 949 */           textView3.setTextSize(14.0f);
/* 950 */           textView3.setGravity(17);
/* 951 */           textView3.setPadding(0, dp(14), 0, dp(4));
/* 952 */           textView3.setOnClickListener(new View.OnClickListener() { // from class: com.batared.SettingsActivity.20
                        @Override // android.view.View.OnClickListener
/* 954 */               public void onClick(View view) {
/* 955 */                   dialog.dismiss();
                        }
                    });
/* 958 */           linearLayout.addView(textView3, new LinearLayout.LayoutParams(-1, -2));
/* 962 */           dialog.setContentView(linearLayout);
/* 963 */           dialog.show();
/* 964 */           Window window = dialog.getWindow();
/* 965 */           if (window != null) {
/* 966 */               window.setBackgroundDrawable(new ColorDrawable(0));
/* 967 */               window.setLayout(Math.round(getResources().getDisplayMetrics().widthPixels * 0.88f), -2);
                    }
                }

                /* 项目支持：项目赞助 / 技术支持 名单 */
/* 2.1.0 */    public void showSupportersDialog() {
                    final Dialog dialog = new Dialog(this);
                    dialog.requestWindowFeature(1);
                    dialog.setCancelable(true);
                    dialog.setCanceledOnTouchOutside(true);
                    LinearLayout linearLayout = new LinearLayout(this);
                    linearLayout.setOrientation(1);
                    linearLayout.setPadding(dp(20), dp(20), dp(20), dp(12));
                    linearLayout.setBackground(roundedBackground(this.cardBackground, dp(20)));
                    TextView textView = new TextView(this);
                    textView.setText("项目支持");
                    textView.setTextColor(this.primaryText);
                    textView.setTextSize(19.0f);
                    textView.setTypeface(null, 1);
                    linearLayout.addView(textView, new LinearLayout.LayoutParams(-1, -2));
                    TextView textView2 = new TextView(this);
                    textView2.setText("感谢以下朋友的赞助与技术支持。");
                    textView2.setTextColor(this.secondaryText);
                    textView2.setTextSize(13.0f);
                    textView2.setLineSpacing(dp(3), 1.0f);
                    LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
                    layoutParams.topMargin = dp(8);
                    layoutParams.bottomMargin = dp(14);
                    linearLayout.addView(textView2, layoutParams);
                    linearLayout.addView(createSupporterRow(R.drawable.avatar_bao, "项目赞助", "精锐的豹勇士"),
                            new LinearLayout.LayoutParams(-1, -2));
                    LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, -2);
                    layoutParams2.topMargin = dp(10);
                    linearLayout.addView(createSupporterRow(R.drawable.avatar_jim, "技术支持", "吉姆"), layoutParams2);
                    TextView textView3 = new TextView(this);
                    textView3.setText("关闭");
                    textView3.setTextColor(this.secondaryText);
                    textView3.setTextSize(14.0f);
                    textView3.setGravity(17);
                    textView3.setPadding(0, dp(14), 0, dp(4));
                    textView3.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            dialog.dismiss();
                        }
                    });
                    linearLayout.addView(textView3, new LinearLayout.LayoutParams(-1, -2));
                    dialog.setContentView(linearLayout);
                    dialog.show();
                    Window window = dialog.getWindow();
                    if (window != null) {
                        window.setBackgroundDrawable(new ColorDrawable(0));
                        window.setLayout(Math.round(getResources().getDisplayMetrics().widthPixels * 0.88f), -2);
                    }
                }

                /* 一行支持名单：左边圆形头像，右边「角色 + 名字」 */
/* 2.1.0 */    private LinearLayout createSupporterRow(int i, String str, String str2) {
                    LinearLayout linearLayout = new LinearLayout(this);
                    linearLayout.setOrientation(0);
                    linearLayout.setGravity(16);
                    linearLayout.setPadding(dp(12), dp(12), dp(12), dp(12));
                    int red = Color.red(this.brandColor);
                    int green = Color.green(this.brandColor);
                    int blue = Color.blue(this.brandColor);
                    linearLayout.setBackground(roundedBackground(
                            Color.argb(this.darkMode ? 42 : 20, red, green, blue), dp(14)));
                    ImageView imageView = new ImageView(this);
                    imageView.setImageResource(i);
                    imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
                    linearLayout.addView(imageView, new LinearLayout.LayoutParams(dp(48), dp(48)));
                    LinearLayout linearLayout2 = new LinearLayout(this);
                    linearLayout2.setOrientation(1);
                    LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
                    layoutParams.leftMargin = dp(12);
                    linearLayout.addView(linearLayout2, layoutParams);
                    TextView textView = new TextView(this);
                    textView.setText(str);
                    textView.setTextColor(this.secondaryText);
                    textView.setTextSize(12.0f);
                    linearLayout2.addView(textView, new LinearLayout.LayoutParams(-1, -2));
                    TextView textView2 = new TextView(this);
                    textView2.setText(str2);
                    textView2.setTextColor(this.primaryText);
                    textView2.setTextSize(16.0f);
                    textView2.setTypeface(null, 1);
                    LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, -2);
                    layoutParams2.topMargin = dp(3);
                    linearLayout2.addView(textView2, layoutParams2);
                    return linearLayout;
                }

/* 973 */       private Button createPaymentButton(String str, int i) {
/* 974 */           Button button = new Button(this);
/* 975 */           button.setText(str);
/* 976 */           button.setTextColor(-1);
/* 977 */           button.setTextSize(16.0f);
/* 978 */           button.setAllCaps(false);
/* 979 */           button.setBackground(roundedBackground(i, dp(14)));
/* 980 */           button.setStateListAnimator(null);
/* 981 */           return button;
                }

                /* JADX INFO: Access modifiers changed from: private */
/* 984 */       public void openWechatPay() {
                    String str;
/* 985 */           if (!isPackageInstalled(WECHAT_PACKAGE)) {
/* 986 */               copyPaymentLink(WECHAT_PAY_URL, "未检测到微信，请安装微信后重试");
/* 987 */               return;
                    }
/* 989 */           boolean zSaveWechatQrToGallery = saveWechatQrToGallery();
/* 990 */           if (launchWechatScanner()) {
/* 993 */               if (zSaveWechatQrToGallery) {
/* 994 */                   str = "收款码已保存到相册，请在微信扫一扫中点击相册选择";
                        } else {
/* 995 */                   str = "请在微信扫一扫中从相册选择收款码";
                        }
/* 996 */               Toast.makeText(this, str, 1).show();
/* 997 */               return;
                    }
/* 999 */           if (zSaveWechatQrToGallery) {
/* 1003 */              Toast.makeText(this, "收款码已保存到相册，请打开微信扫一扫并从相册选择", 1).show();
                    } else {
/* 1005 */              copyPaymentLink(WECHAT_PAY_URL, "无法打开微信，请手动扫描收款码");
                    }
                }

/* 1009 */      private boolean launchWechatScanner() {
/* 1010 */          String[] strArr = {"weixin://scanqrcode", "weixin://dl/scan"};
                    for (int i = 0; i < 2; i++) {
                        String str = strArr[i];
/* 1015 */              if (tryStartPayment(new Intent("android.intent.action.VIEW", Uri.parse(str)), WECHAT_PACKAGE) || tryStartPayment(new Intent("android.intent.action.VIEW", Uri.parse(str)), null)) {
                            return true;
                        }
                    }
/* 1027 */          Intent launchIntentForPackage = getPackageManager().getLaunchIntentForPackage(WECHAT_PACKAGE);
/* 1028 */          if (launchIntentForPackage != null) {
                        try {
/* 1030 */                  startActivity(launchIntentForPackage);
                            return true;
                        } catch (Exception e) {
                        }
                    }
/* 1014 */          return false;
                }

/* 1038 */      private boolean saveWechatQrToGallery() {
/* 1039 */          Bitmap bitmapDecodeResource = BitmapFactory.decodeResource(getResources(), R.drawable.wechat_pay_qr);
                    if (bitmapDecodeResource == null) {
/* 1041 */              return false;
                    }
/* 1045 */          String str = "Batared_微信收款码_" + System.currentTimeMillis() + ".png";
                    try {
/* 1047 */              if (Build.VERSION.SDK_INT < 29) {
/* 1078 */                  File file = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "Batared");
/* 1082 */                  if (!file.exists() && !file.mkdirs()) {
/* 1102 */                      bitmapDecodeResource.recycle();
/* 1041 */                      return false;
                            }
/* 1085 */                  File file2 = new File(file, str);
/* 1086 */                  FileOutputStream fileOutputStream = new FileOutputStream(file2);
                            try {
/* 1088 */                      bitmapDecodeResource.compress(Bitmap.CompressFormat.PNG, 100, fileOutputStream);
/* 1089 */                      fileOutputStream.flush();
/* 1091 */                      fileOutputStream.close();
/* 1093 */                      MediaScannerConnection.scanFile(this, new String[]{file2.getAbsolutePath()}, new String[]{"image/png"}, null);
/* 1102 */                      bitmapDecodeResource.recycle();
                                return true;
                            } catch (Throwable th) {
                                fileOutputStream.close();
/* 1092 */                      throw th;
                            }
                        }
/* 1048 */              ContentValues contentValues = new ContentValues();
/* 1049 */              contentValues.put("_display_name", str);
/* 1050 */              contentValues.put("mime_type", "image/png");
/* 1051 */              contentValues.put("relative_path", Environment.DIRECTORY_PICTURES + "/Batared");
/* 1039 */              contentValues.put("is_pending", (Integer) 1);
/* 1055 */              Uri uriInsert = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues);
/* 1057 */              if (uriInsert == null) {
/* 1102 */                  bitmapDecodeResource.recycle();
/* 1041 */                  return false;
                        }
/* 1061 */              OutputStream outputStreamOpenOutputStream = getContentResolver().openOutputStream(uriInsert);
/* 1062 */              if (outputStreamOpenOutputStream == null) {
/* 1063 */                  getContentResolver().delete(uriInsert, null, null);
/* 1102 */                  bitmapDecodeResource.recycle();
/* 1041 */                  return false;
                        }
                        try {
/* 1067 */                  bitmapDecodeResource.compress(Bitmap.CompressFormat.PNG, 100, outputStreamOpenOutputStream);
/* 1068 */                  outputStreamOpenOutputStream.flush();
/* 1070 */                  outputStreamOpenOutputStream.close();
/* 1072 */                  ContentValues contentValues2 = new ContentValues();
/* 1039 */                  contentValues2.put("is_pending", (Integer) 0);
/* 1074 */                  getContentResolver().update(uriInsert, contentValues2, null, null);
/* 1102 */                  bitmapDecodeResource.recycle();
                            return true;
                        } catch (Throwable th2) {
                            outputStreamOpenOutputStream.close();
/* 1071 */                  throw th2;
                        }
                    } catch (Exception e) {
/* 1102 */              bitmapDecodeResource.recycle();
/* 1041 */              return false;
                    } catch (Throwable th3) {
                        bitmapDecodeResource.recycle();
/* 1103 */              throw th3;
                    }
                }

/* 1107 */      private boolean isPackageInstalled(String str) {
                    try {
/* 1108 */              getPackageManager().getPackageInfo(str, 0);
/* 1109 */              return true;
                    } catch (Exception e) {
/* 1108 */              return false;
                    }
                }

                /* JADX INFO: Access modifiers changed from: private */
/* 1115 */      public void openAlipay() {
/* 1116 */          Toast.makeText(this, "正在打开支付宝", 0).show();
/* 1117 */          String strEncode = Uri.encode(ALIPAY_QR_URL);
/* 1118 */          String[] strArr = {"alipays://platformapi/startapp?saId=10000007&qrcode=" + strEncode, "alipayqr://platformapi/startapp?saId=10000007&qrcode=" + strEncode};
                    for (int i = 0; i < 2; i++) {
                        String str = strArr[i];
/* 1123 */              if (tryStartPayment(new Intent("android.intent.action.VIEW", Uri.parse(str)), ALIPAY_PACKAGE) || tryStartPayment(new Intent("android.intent.action.VIEW", Uri.parse(str)), null)) {
/* 1131 */                  return;
                        }
                    }
/* 1134 */          if (!tryStartPayment(new Intent("android.intent.action.VIEW", Uri.parse(ALIPAY_QR_URL)), ALIPAY_PACKAGE) && !tryStartPayment(new Intent("android.intent.action.VIEW", Uri.parse(ALIPAY_QR_URL)), null)) {
/* 1117 */              copyPaymentLink(ALIPAY_QR_URL, "未检测到支付宝，支付链接已复制");
                    }
                }

/* 1147 */      private boolean tryStartPayment(Intent intent, String str) {
/* 1148 */          if (str != null) {
/* 1149 */              intent.setPackage(str);
                    }
                    try {
/* 1152 */              startActivity(intent);
/* 1153 */              return true;
                    } catch (Exception e) {
/* 1155 */              return false;
                    }
                }

/* 1159 */      private void copyPaymentLink(String str, String str2) {
/* 1161 */          ClipboardManager clipboardManager = (ClipboardManager) getSystemService("clipboard");
/* 1162 */          if (clipboardManager != null) {
/* 1163 */              clipboardManager.setPrimaryClip(ClipData.newPlainText("赞赏链接", str));
                    }
/* 1165 */          Toast.makeText(this, str2, 1).show();
                }

                /* ================= 2.1.0 增强功能弹窗 ================= */

                private interface OnIndexPicked {
                    void onPick(int index);
                }

                private interface OnTextPicked {
                    void onPick(String text);
                }

                private void toast(String message) {
                    Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
                }

                private String keywordSummary() {
                    String value = AppSettings.getFilterKeywords(this);
                    if (value.trim().isEmpty()) {
                        return "未设置";
                    }
                    return countTokens(value) + " 个词";
                }

                private String authorSummary() {
                    String value = AppSettings.getFilterAuthors(this);
                    if (value.trim().isEmpty()) {
                        return "未设置";
                    }
                    return countTokens(value) + " 位博主";
                }

                private int countTokens(String value) {
                    int count = 0;
                    for (String token : value.split("[,，\\n]")) {
                        if (!token.trim().isEmpty()) {
                            count++;
                        }
                    }
                    return count;
                }

                /* ================= 2.1.4 护眼模式 ================= */

                /* 设置页自己也挂色膜：一边调一边就能看到效果 */
                private void appEyeCare() {
                    EyeCareOverlay.refresh(this);
                }

                private GradientDrawable swatchBackground(int color, boolean selected) {
                    GradientDrawable drawable = new GradientDrawable();
                    drawable.setShape(GradientDrawable.RECTANGLE);
                    drawable.setCornerRadius(dp(12));
                    drawable.setColor(0xFF000000 | (color & 0x00FFFFFF));
                    if (selected) {
                        drawable.setStroke(dp(3), this.darkMode ? -1 : Color.rgb(30, 30, 32));
                    }
                    return drawable;
                }

                private void showEyeCareColorDialog() {
                    final int original = AppSettings.getEyeCareColor(this);
                    final int[] color = {original};
                    final float[] hsv = new float[3];
                    Color.colorToHSV(original, hsv);

                    final Dialog dialog = new Dialog(this);
                    dialog.requestWindowFeature(1);
                    dialog.setCancelable(true);
                    dialog.setCanceledOnTouchOutside(true);

                    LinearLayout card = new LinearLayout(this);
                    card.setOrientation(1);
                    card.setPadding(dp(20), dp(20), dp(20), dp(16));
                    card.setBackground(roundedBackground(this.cardBackground, dp(20)));

                    TextView titleView = new TextView(this);
                    titleView.setText("护眼色");
                    titleView.setTextColor(this.primaryText);
                    titleView.setTextSize(18.0f);
                    titleView.setTypeface(null, 1);
                    card.addView(titleView, new LinearLayout.LayoutParams(-1, -2));

                    final TextView hintView = new TextView(this);
                    hintView.setText("先点一个预设，或者拖下面三根滑杆自己调");
                    hintView.setTextColor(this.secondaryText);
                    hintView.setTextSize(12.0f);
                    LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(-1, -2);
                    hintParams.topMargin = dp(5);
                    hintParams.bottomMargin = dp(12);
                    card.addView(hintView, hintParams);

                    final View preview = new View(this);
                    preview.setBackground(roundedBackground(0xFF000000 | (color[0] & 0x00FFFFFF), dp(14)));
                    LinearLayout.LayoutParams previewParams = new LinearLayout.LayoutParams(-1, dp(56));
                    previewParams.bottomMargin = dp(12);
                    card.addView(preview, previewParams);

                    final View[] swatches = new View[AppSettings.EYE_CARE_PRESETS.length];
                    LinearLayout presetRow = new LinearLayout(this);
                    presetRow.setOrientation(0);
                    for (int i = 0; i < AppSettings.EYE_CARE_PRESETS.length; i++) {
                        final int preset = AppSettings.EYE_CARE_PRESETS[i];
                        final View swatch = new View(this);
                        swatch.setBackground(swatchBackground(preset, (preset & 0x00FFFFFF) == (color[0] & 0x00FFFFFF)));
                        LinearLayout.LayoutParams swatchParams =
                                new LinearLayout.LayoutParams(0, dp(40), 1.0f);
                        if (i > 0) {
                            swatchParams.leftMargin = dp(8);
                        }
                        swatch.setClickable(true);
                        swatch.setOnClickListener(new View.OnClickListener() {
                            @Override // android.view.View.OnClickListener
                            public void onClick(View view) {
                                color[0] = preset;
                                Color.colorToHSV(preset, hsv);
                                preview.setBackground(roundedBackground(0xFF000000 | (preset & 0x00FFFFFF), dp(14)));
                                hintView.setText(AppSettings.EYE_CARE_PRESET_NAMES[indexOfPreset(preset)]
                                        + "　" + String.format("#%06X", preset & 0x00FFFFFF));
                                refreshSwatches(swatches, preset);
                            }
                        });
                        swatches[i] = swatch;
                        presetRow.addView(swatch, swatchParams);
                    }
                    card.addView(presetRow, new LinearLayout.LayoutParams(-1, -2));

                    addColorSlider(card, "色相", 0, 360, Math.round(hsv[0]), new OnIndexPicked() {
                        @Override
                        public void onPick(int value) {
                            hsv[0] = value;
                            applyHsv(color, hsv, preview, hintView, swatches);
                        }
                    });
                    addColorSlider(card, "饱和度", 0, 100, Math.round(hsv[1] * 100), new OnIndexPicked() {
                        @Override
                        public void onPick(int value) {
                            hsv[1] = value / 100f;
                            applyHsv(color, hsv, preview, hintView, swatches);
                        }
                    });
                    addColorSlider(card, "明度", 55, 100, Math.round(hsv[2] * 100), new OnIndexPicked() {
                        @Override
                        public void onPick(int value) {
                            hsv[2] = value / 100f;
                            applyHsv(color, hsv, preview, hintView, swatches);
                        }
                    });

                    LinearLayout buttons = new LinearLayout(this);
                    buttons.setOrientation(0);
                    Button cancel = new Button(this);
                    cancel.setText("取消");
                    cancel.setAllCaps(false);
                    cancel.setTextSize(15.0f);
                    cancel.setTextColor(this.primaryText);
                    cancel.setBackground(roundedBackground(editBackground(), dp(23)));
                    cancel.setStateListAnimator(null);
                    cancel.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            AppSettings.setEyeCareColor(SettingsActivity.this, original);
                            dialog.dismiss();
                        }
                    });
                    Button confirm = new Button(this);
                    confirm.setText("应用");
                    confirm.setAllCaps(false);
                    confirm.setTextSize(15.0f);
                    confirm.setTextColor(-1);
                    confirm.setBackground(roundedBackground(this.brandColor, dp(23)));
                    confirm.setStateListAnimator(null);
                    confirm.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            AppSettings.setEyeCareColor(SettingsActivity.this, color[0]);
                            dialog.dismiss();
                        }
                    });
                    LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(0, dp(44), 1.0f);
                    buttons.addView(cancel, buttonParams);
                    LinearLayout.LayoutParams confirmParams = new LinearLayout.LayoutParams(0, dp(44), 1.0f);
                    confirmParams.leftMargin = dp(10);
                    buttons.addView(confirm, confirmParams);
                    LinearLayout.LayoutParams buttonsParams = new LinearLayout.LayoutParams(-1, -2);
                    buttonsParams.topMargin = dp(14);
                    card.addView(buttons, buttonsParams);

                    dialog.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
                        @Override // android.content.DialogInterface.OnDismissListener
                        public void onDismiss(android.content.DialogInterface dialogInterface) {
                            rebuildPage();
                        }
                    });
                    dialog.setContentView(card);
                    dialog.show();
                    Window window = dialog.getWindow();
                    if (window != null) {
                        window.setBackgroundDrawable(new ColorDrawable(0));
                        window.setLayout(Math.round(getResources().getDisplayMetrics().widthPixels * 0.92f), -2);
                    }
                }

                private int indexOfPreset(int color) {
                    for (int i = 0; i < AppSettings.EYE_CARE_PRESETS.length; i++) {
                        if ((AppSettings.EYE_CARE_PRESETS[i] & 0x00FFFFFF) == (color & 0x00FFFFFF)) {
                            return i;
                        }
                    }
                    return 0;
                }

                private void refreshSwatches(View[] swatches, int selected) {
                    for (int i = 0; i < swatches.length; i++) {
                        swatches[i].setBackground(swatchBackground(AppSettings.EYE_CARE_PRESETS[i],
                                (AppSettings.EYE_CARE_PRESETS[i] & 0x00FFFFFF) == (selected & 0x00FFFFFF)));
                    }
                }

                private void applyHsv(int[] color, float[] hsv, View preview, TextView hint,
                                      View[] swatches) {
                    color[0] = Color.HSVToColor(new float[]{hsv[0], hsv[1], hsv[2]});
                    preview.setBackground(roundedBackground(0xFF000000 | (color[0] & 0x00FFFFFF), dp(14)));
                    hint.setText("自定义　" + String.format("#%06X", color[0] & 0x00FFFFFF));
                    refreshSwatches(swatches, color[0]);
                    AppSettings.setEyeCareColor(this, color[0]);
                    appEyeCare();
                }

                private void addColorSlider(LinearLayout card, String label, int min, int max,
                                            int value, final OnIndexPicked picked) {
                    LinearLayout header = new LinearLayout(this);
                    header.setOrientation(0);
                    header.setGravity(16);
                    LinearLayout.LayoutParams headerParams = new LinearLayout.LayoutParams(-1, -2);
                    headerParams.topMargin = dp(10);
                    TextView name = new TextView(this);
                    name.setText(label);
                    name.setTextColor(this.primaryText);
                    name.setTextSize(13.0f);
                    header.addView(name, new LinearLayout.LayoutParams(0, -2, 1.0f));
                    final TextView number = new TextView(this);
                    number.setText(String.valueOf(value));
                    number.setTextColor(this.secondaryText);
                    number.setTextSize(12.0f);
                    header.addView(number, new LinearLayout.LayoutParams(-2, -2));
                    card.addView(header, headerParams);

                    SeekBar bar = new SeekBar(this);
                    bar.setMax(max - min);
                    bar.setProgress(Math.max(0, Math.min(max - min, value - min)));
                    bar.setProgressTintList(ColorStateList.valueOf(this.brandColor));
                    bar.setThumbTintList(ColorStateList.valueOf(this.brandColor));
                    bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                        @Override // android.widget.SeekBar.OnSeekBarChangeListener
                        public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                            number.setText(String.valueOf(progress + min));
                            picked.onPick(progress + min);
                        }

                        @Override // android.widget.SeekBar.OnSeekBarChangeListener
                        public void onStartTrackingTouch(SeekBar seekBar) {
                        }

                        @Override // android.widget.SeekBar.OnSeekBarChangeListener
                        public void onStopTrackingTouch(SeekBar seekBar) {
                        }
                    });
                    card.addView(bar, new LinearLayout.LayoutParams(-1, dp(36)));
                }

                private void showKeywordDialog() {
                    showInputDialog("屏蔽关键词",
                            "一行一个，或用逗号分隔。标题、正文、作者命中任意一个就隐藏",
                            AppSettings.getFilterKeywords(this), new OnTextPicked() {
                                @Override
                                public void onPick(String text) {
                                    AppSettings.setFilterKeywords(SettingsActivity.this, text);
                                    toast(countTokens(text) == 0 ? "已清空屏蔽词"
                                            : "已保存 " + countTokens(text) + " 个屏蔽词");
                                    rebuildPage();
                                }
                            });
                }

                private void showAuthorDialog() {
                    showInputDialog("屏蔽博主",
                            "一行一个昵称，命中后信息流里该作者的笔记直接隐藏",
                            AppSettings.getFilterAuthors(this), new OnTextPicked() {
                                @Override
                                public void onPick(String text) {
                                    AppSettings.setFilterAuthors(SettingsActivity.this, text);
                                    toast(countTokens(text) == 0 ? "已清空屏蔽博主"
                                            : "已保存 " + countTokens(text) + " 位博主");
                                    rebuildPage();
                                }
                            });
                }

                private void rebuildPage() {
                    /* 设置页本身不用重建，只刷新当前界面上的摘要文字 */
                    recreate();
                }

                private void showChoiceDialog(String title, String hint, String[] labels,
                                              int selected, final OnIndexPicked picked) {
                    final Dialog dialog = new Dialog(this);
                    dialog.requestWindowFeature(1);
                    dialog.setCancelable(true);
                    dialog.setCanceledOnTouchOutside(true);

                    LinearLayout card = new LinearLayout(this);
                    card.setOrientation(1);
                    card.setPadding(dp(20), dp(20), dp(20), dp(10));
                    card.setBackground(roundedBackground(this.cardBackground, dp(20)));

                    TextView titleView = new TextView(this);
                    titleView.setText(title);
                    titleView.setTextColor(this.primaryText);
                    titleView.setTextSize(18.0f);
                    titleView.setTypeface(null, 1);
                    card.addView(titleView, new LinearLayout.LayoutParams(-1, -2));

                    TextView hintView = new TextView(this);
                    hintView.setText(hint);
                    hintView.setTextColor(this.secondaryText);
                    hintView.setTextSize(12.0f);
                    hintView.setLineSpacing(dp(2), 1.0f);
                    LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(-1, -2);
                    hintParams.topMargin = dp(5);
                    hintParams.bottomMargin = dp(10);
                    card.addView(hintView, hintParams);

                    for (int i = 0; i < labels.length; i++) {
                        final int index = i;
                        LinearLayout row = new LinearLayout(this);
                        row.setOrientation(0);
                        row.setGravity(16);
                        row.setMinimumHeight(dp(50));
                        row.setPadding(dp(14), dp(8), dp(14), dp(8));
                        row.setClickable(true);
                        row.setFocusable(true);
                        if (i == selected) {
                            row.setBackground(roundedBackground(
                                    ThemeColor.withAlpha(this.brandColor, 28), dp(13)));
                        }
                        TextView label = new TextView(this);
                        label.setText(labels[i]);
                        label.setTextColor(i == selected ? this.brandColor : this.primaryText);
                        label.setTextSize(15.0f);
                        row.addView(label, new LinearLayout.LayoutParams(0, -2, 1.0f));
                        row.setOnClickListener(new View.OnClickListener() {
                            @Override // android.view.View.OnClickListener
                            public void onClick(View view) {
                                dialog.dismiss();
                                picked.onPick(index);
                            }
                        });
                        card.addView(row, new LinearLayout.LayoutParams(-1, -2));
                    }

                    TextView cancel = new TextView(this);
                    cancel.setText("取消");
                    cancel.setTextColor(this.secondaryText);
                    cancel.setTextSize(14.0f);
                    cancel.setGravity(17);
                    cancel.setPadding(0, dp(14), 0, dp(6));
                    cancel.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            dialog.dismiss();
                        }
                    });
                    card.addView(cancel, new LinearLayout.LayoutParams(-1, -2));

                    dialog.setContentView(card);
                    dialog.show();
                    Window window = dialog.getWindow();
                    if (window != null) {
                        window.setBackgroundDrawable(new ColorDrawable(0));
                        window.setLayout(Math.round(getResources().getDisplayMetrics().widthPixels * 0.88f), -2);
                    }
                }

                private void showInputDialog(String title, String hint, String initial,
                                             final OnTextPicked picked) {
                    final Dialog dialog = new Dialog(this);
                    dialog.requestWindowFeature(1);
                    dialog.setCancelable(true);
                    dialog.setCanceledOnTouchOutside(true);

                    LinearLayout card = new LinearLayout(this);
                    card.setOrientation(1);
                    card.setPadding(dp(20), dp(20), dp(20), dp(16));
                    card.setBackground(roundedBackground(this.cardBackground, dp(20)));

                    TextView titleView = new TextView(this);
                    titleView.setText(title);
                    titleView.setTextColor(this.primaryText);
                    titleView.setTextSize(18.0f);
                    titleView.setTypeface(null, 1);
                    card.addView(titleView, new LinearLayout.LayoutParams(-1, -2));

                    TextView hintView = new TextView(this);
                    hintView.setText(hint);
                    hintView.setTextColor(this.secondaryText);
                    hintView.setTextSize(12.0f);
                    hintView.setLineSpacing(dp(2), 1.0f);
                    LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(-1, -2);
                    hintParams.topMargin = dp(5);
                    hintParams.bottomMargin = dp(10);
                    card.addView(hintView, hintParams);

                    final android.widget.EditText input = new android.widget.EditText(this);
                    input.setText(initial == null ? "" : initial);
                    input.setTextSize(14.0f);
                    input.setTextColor(this.primaryText);
                    input.setHintTextColor(this.secondaryText);
                    input.setHint("一行一个");
                    input.setMinLines(3);
                    input.setMaxLines(8);
                    input.setGravity(48);
                    input.setBackground(roundedBackground(this.editBackground(), dp(12)));
                    input.setPadding(dp(12), dp(10), dp(12), dp(10));
                    card.addView(input, new LinearLayout.LayoutParams(-1, -2));

                    Button confirm = new Button(this);
                    confirm.setText("保存");
                    confirm.setAllCaps(false);
                    confirm.setTextSize(15.0f);
                    confirm.setTextColor(-1);
                    confirm.setBackground(roundedBackground(this.brandColor, dp(23)));
                    confirm.setStateListAnimator(null);
                    confirm.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            String text = input.getText() == null ? "" : input.getText().toString();
                            dialog.dismiss();
                            picked.onPick(text.trim());
                        }
                    });
                    LinearLayout.LayoutParams confirmParams = new LinearLayout.LayoutParams(-1, dp(44));
                    confirmParams.topMargin = dp(12);
                    card.addView(confirm, confirmParams);

                    dialog.setContentView(card);
                    dialog.show();
                    Window window = dialog.getWindow();
                    if (window != null) {
                        window.setBackgroundDrawable(new ColorDrawable(0));
                        window.setLayout(Math.round(getResources().getDisplayMetrics().widthPixels * 0.9f), -2);
                    }
                }

                private int editBackground() {
                    return this.darkMode ? android.graphics.Color.rgb(42, 44, 50)
                            : android.graphics.Color.rgb(244, 244, 247);
                }

                /* ==================== 2.1.5 合并后的设置面板 ==================== */

                /* 外观与主题：主题色 · 原生主题 · 顶部 Logo 收进一个弹窗 */
                private String appearanceSummary() {
                    return ThemeColor.presetName(this.brandColor);
                }

                private String eyeCareSummary() {
                    String detail = AppSettings.eyeCareColorName(this)
                            + " · " + AppSettings.eyeCareStrengthName(this);
                    return (AppSettings.isEyeCareEnabled(this) ? "已开启 · " : "未开启 · ") + detail;
                }

                private void refreshEyeCareSummary() {
                    if (this.eyeCareSummaryView != null) {
                        this.eyeCareSummaryView.setText(eyeCareSummary());
                    }
                }

                private void refreshAppearanceSummary() {
                    if (this.appearanceSummaryView != null) {
                        this.appearanceSummaryView.setText(appearanceSummary());
                    }
                }

                /* 面板里的小标题：左边名字，右边当前值（返回右边那个 TextView，方便就地改） */
                /* 弹窗内容超过一屏时，ScrollView 会把卡片底边裁成直角。
                   给滚动容器本身套一层圆角裁剪，上下两端任何时候都是圆的。 */
                private void roundScroller(ScrollView scroller, int color) {
                    final int radius = dp(20);
                    scroller.setBackground(roundedBackground(color, radius));
                    scroller.setOutlineProvider(new android.view.ViewOutlineProvider() {
                        @Override
                        public void getOutline(android.view.View view, android.graphics.Outline outline) {
                            outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), radius);
                        }
                    });
                    scroller.setClipToOutline(true);
                }

                private TextView addPanelLabel(LinearLayout card, String label) {
                    LinearLayout header = new LinearLayout(this);
                    header.setOrientation(0);
                    header.setGravity(16);
                    LinearLayout.LayoutParams headerParams = new LinearLayout.LayoutParams(-1, -2);
                    headerParams.topMargin = dp(16);
                    headerParams.bottomMargin = dp(8);
                    TextView name = new TextView(this);
                    name.setText(label);
                    name.setTextColor(this.primaryText);
                    name.setTextSize(14.0f);
                    name.setTypeface(null, 1);
                    header.addView(name, new LinearLayout.LayoutParams(0, -2, 1.0f));
                    TextView value = new TextView(this);
                    value.setTextColor(this.secondaryText);
                    value.setTextSize(12.0f);
                    header.addView(value, new LinearLayout.LayoutParams(-2, -2));
                    card.addView(header, headerParams);
                    return value;
                }

                private void paintThemeCell(TextView circle, TextView label, int color, boolean selected) {
                    GradientDrawable shape = new GradientDrawable();
                    shape.setShape(GradientDrawable.OVAL);
                    shape.setColor(color);
                    shape.setStroke(dp(selected ? 2 : 1),
                            selected ? this.primaryText : Color.argb(38, 0, 0, 0));
                    circle.setBackground(shape);
                    circle.setText(selected ? "✓" : "");
                    circle.setTextColor(ThemeColor.onPrimary(color));
                    label.setText(ThemeColor.presetName(color));
                    label.setTextColor(selected ? this.primaryText : this.secondaryText);
                }

                /* 「阅读增强」行右侧摘要：开着哪几项就写哪几项，全开 / 全关单独给一句话 */
                private String readingSummary() {
                    String[] names = {"纯净阅读", "隐藏顶栏", "沉浸浏览", "下滑隐藏"};
                    boolean[] states = {
                            AppSettings.isCleanReadingEnabled(this),
                            AppSettings.isHideWebHeader(this),
                            AppSettings.isImmersiveBrowsingEnabled(this),
                            AppSettings.isHideBottomBarOnScroll(this)};
                    StringBuilder builder = new StringBuilder();
                    int count = 0;
                    for (int i = 0; i < states.length; i++) {
                        if (!states[i]) {
                            continue;
                        }
                        count++;
                        if (builder.length() > 0) {
                            builder.append(" · ");
                        }
                        builder.append(names[i]);
                    }
                    if (count == 0) {
                        return "全部关闭";
                    }
                    if (count == states.length) {
                        return "全部开启";
                    }
                    return builder.toString();
                }

                private void refreshReadingSummary() {
                    if (this.readingSummaryView != null) {
                        this.readingSummaryView.setText(readingSummary());
                    }
                }

                /* 阅读增强：纯净阅读 / 隐藏网页顶栏 / 沉浸浏览 / 下滑隐藏底栏 + 底栏设置，一页收完 */
                private void showReadingDialog() {
                    final Dialog dialog = new Dialog(this);
                    dialog.requestWindowFeature(1);
                    dialog.setCancelable(true);
                    dialog.setCanceledOnTouchOutside(true);

                    LinearLayout card = new LinearLayout(this);
                    card.setOrientation(1);
                    card.setPadding(dp(20), dp(20), dp(20), dp(14));
                    card.setBackground(roundedBackground(this.cardBackground, dp(20)));

                    TextView title = new TextView(this);
                    title.setText("阅读增强");
                    title.setTextColor(this.primaryText);
                    title.setTextSize(19.0f);
                    title.setTypeface(null, 1);
                    card.addView(title, new LinearLayout.LayoutParams(-1, -2));

                    TextView hint = new TextView(this);
                    hint.setText("笔记页怎么显示都在这一页；底栏的显隐和排序也在下面");
                    hint.setTextColor(this.secondaryText);
                    hint.setTextSize(12.0f);
                    hint.setLineSpacing(dp(2), 1.0f);
                    LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(-1, -2);
                    hintParams.topMargin = dp(6);
                    card.addView(hint, hintParams);

                    LinearLayout switchCard = new LinearLayout(this);
                    switchCard.setOrientation(1);
                    switchCard.setBackground(roundedBackground(
                            ThemeColor.withAlpha(this.primaryText, 10), dp(14)));
                    LinearLayout.LayoutParams switchCardParams =
                            new LinearLayout.LayoutParams(-1, -2);
                    switchCardParams.topMargin = dp(14);
                    card.addView(switchCard, switchCardParams);

                    addPanelSwitchRow(switchCard, "纯净阅读模式",
                            "剥掉评论、推荐和底栏，只留正文与图片",
                            AppSettings.isCleanReadingEnabled(this),
                            new CompoundButton.OnCheckedChangeListener() {
                                @Override // android.widget.CompoundButton.OnCheckedChangeListener
                                public void onCheckedChanged(CompoundButton compoundButton, boolean enabled) {
                                    AppSettings.setCleanReadingEnabled(SettingsActivity.this, enabled);
                                    refreshReadingSummary();
                                }
                            });
                    addPanelSwitchRow(switchCard, "隐藏网页顶栏",
                            "笔记页去掉站点顶部导航，阅读区域更大",
                            AppSettings.isHideWebHeader(this),
                            new CompoundButton.OnCheckedChangeListener() {
                                @Override // android.widget.CompoundButton.OnCheckedChangeListener
                                public void onCheckedChanged(CompoundButton compoundButton, boolean enabled) {
                                    AppSettings.setHideWebHeader(SettingsActivity.this, enabled);
                                    refreshReadingSummary();
                                }
                            });
                    addPanelSwitchRow(switchCard, "沉浸浏览",
                            "打开笔记时全屏展示图片和视频",
                            AppSettings.isImmersiveBrowsingEnabled(this),
                            new CompoundButton.OnCheckedChangeListener() {
                                @Override // android.widget.CompoundButton.OnCheckedChangeListener
                                public void onCheckedChanged(CompoundButton compoundButton, boolean enabled) {
                                    AppSettings.setImmersiveBrowsingEnabled(SettingsActivity.this, enabled);
                                    refreshReadingSummary();
                                }
                            });
                    addPanelSwitchRow(switchCard, "下滑隐藏底栏",
                            "向下滚动时自动隐藏，向上滚动立即显示",
                            AppSettings.isHideBottomBarOnScroll(this),
                            new CompoundButton.OnCheckedChangeListener() {
                                @Override // android.widget.CompoundButton.OnCheckedChangeListener
                                public void onCheckedChanged(CompoundButton compoundButton, boolean enabled) {
                                    AppSettings.setHideBottomBarOnScroll(SettingsActivity.this, enabled);
                                    refreshReadingSummary();
                                }
                            });

                    /* 底栏设置：和上面四项放在同一页，点开原本的显隐 / 排序面板 */
                    LinearLayout bottomRow = new LinearLayout(this);
                    bottomRow.setOrientation(0);
                    bottomRow.setGravity(16);
                    bottomRow.setMinimumHeight(dp(56));
                    bottomRow.setPadding(dp(12), dp(4), dp(10), dp(4));
                    bottomRow.setClickable(true);
                    bottomRow.setFocusable(true);
                    LinearLayout bottomTexts = new LinearLayout(this);
                    bottomTexts.setOrientation(1);
                    TextView bottomName = new TextView(this);
                    bottomName.setText("底栏设置");
                    bottomName.setTextColor(this.primaryText);
                    bottomName.setTextSize(14.0f);
                    bottomTexts.addView(bottomName, new LinearLayout.LayoutParams(-1, -2));
                    TextView bottomDesc = new TextView(this);
                    bottomDesc.setText(bottomBarSummary());
                    bottomDesc.setTextColor(this.secondaryText);
                    bottomDesc.setTextSize(11.0f);
                    LinearLayout.LayoutParams bottomDescParams =
                            new LinearLayout.LayoutParams(-1, -2);
                    bottomDescParams.topMargin = dp(1);
                    bottomTexts.addView(bottomDesc, bottomDescParams);
                    bottomRow.addView(bottomTexts, new LinearLayout.LayoutParams(0, -2, 1.0f));
                    ImageView chevron = new ImageView(this);
                    chevron.setImageResource(R.drawable.ic_chevron_right);
                    chevron.setImageTintList(ColorStateList.valueOf(this.secondaryText));
                    bottomRow.addView(chevron, new LinearLayout.LayoutParams(dp(20), dp(20)));
                    bottomRow.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            Haptics.play(view.getContext(), Haptics.TAP);
                            /* 先收面板再开底栏设置，两层弹窗叠着容易顾此失彼 */
                            dialog.dismiss();
                            SettingsActivity.this.showBottomBarSettingsDialog();
                        }
                    });
                    card.addView(bottomRow, new LinearLayout.LayoutParams(-1, -2));

                    Button done = new Button(this);
                    done.setText("完成");
                    done.setAllCaps(false);
                    done.setTextSize(15.0f);
                    done.setTextColor(-1);
                    done.setBackground(roundedBackground(this.brandColor, dp(23)));
                    done.setStateListAnimator(null);
                    done.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            dialog.dismiss();
                        }
                    });
                    LinearLayout.LayoutParams doneParams = new LinearLayout.LayoutParams(-1, dp(44));
                    doneParams.topMargin = dp(16);
                    card.addView(done, doneParams);

                    dialog.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
                        @Override // android.content.DialogInterface.OnDismissListener
                        public void onDismiss(android.content.DialogInterface dialogInterface) {
                            refreshReadingSummary();
                        }
                    });

                    ScrollView scroller = new ScrollView(this);
                    scroller.setFillViewport(false);
                    roundScroller(scroller, this.cardBackground);
                    scroller.addView(card, new ScrollView.LayoutParams(-1, -2));
                    dialog.setContentView(scroller);
                    dialog.show();
                    Window window = dialog.getWindow();
                    if (window != null) {
                        window.setBackgroundDrawable(new ColorDrawable(0));
                        window.setLayout(Math.round(getResources().getDisplayMetrics().widthPixels * 0.92f), -2);
                    }
                }

                /* 面板里的一行开关：左边标题 + 说明，右边开关，行间自动补分隔线 */
                private void addPanelSwitchRow(LinearLayout card, String name, String desc,
                                               boolean checked,
                                               final CompoundButton.OnCheckedChangeListener listener) {
                    if (card.getChildCount() > 0) {
                        View divider = new View(this);
                        divider.setBackgroundColor(this.dividerColor);
                        LinearLayout.LayoutParams dividerParams =
                                new LinearLayout.LayoutParams(-1, dp(1));
                        dividerParams.leftMargin = dp(12);
                        dividerParams.rightMargin = dp(12);
                        card.addView(divider, dividerParams);
                    }
                    LinearLayout row = new LinearLayout(this);
                    row.setOrientation(0);
                    row.setGravity(16);
                    row.setMinimumHeight(dp(58));
                    row.setPadding(dp(12), dp(6), dp(8), dp(6));
                    LinearLayout texts = new LinearLayout(this);
                    texts.setOrientation(1);
                    TextView nameView = new TextView(this);
                    nameView.setText(name);
                    nameView.setTextColor(this.primaryText);
                    nameView.setTextSize(14.0f);
                    texts.addView(nameView, new LinearLayout.LayoutParams(-1, -2));
                    TextView descView = new TextView(this);
                    descView.setText(desc);
                    descView.setTextColor(this.secondaryText);
                    descView.setTextSize(11.0f);
                    LinearLayout.LayoutParams descParams = new LinearLayout.LayoutParams(-1, -2);
                    descParams.topMargin = dp(1);
                    texts.addView(descView, descParams);
                    row.addView(texts, new LinearLayout.LayoutParams(0, -2, 1.0f));
                    Switch toggle = new Switch(this);
                    toggle.setChecked(checked);
                    int[][] states = {new int[]{android.R.attr.state_checked}, new int[0]};
                    toggle.setThumbTintList(new ColorStateList(states,
                            new int[]{this.brandColor, Color.rgb(185, 185, 185)}));
                    toggle.setTrackTintList(new ColorStateList(states,
                            new int[]{ThemeColor.withAlpha(this.brandColor, 80),
                                    Color.argb(55, 140, 140, 140)}));
                    toggle.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                        @Override // android.widget.CompoundButton.OnCheckedChangeListener
                        public void onCheckedChanged(CompoundButton compoundButton, boolean isChecked) {
                            Haptics.play(compoundButton.getContext(), Haptics.TAP);
                            if (listener != null) {
                                listener.onCheckedChanged(compoundButton, isChecked);
                            }
                        }
                    });
                    row.addView(toggle, new LinearLayout.LayoutParams(-2, -2));
                    card.addView(row, new LinearLayout.LayoutParams(-1, -2));
                }

                /* 内容过滤：三项共用一行，摘要写当前设了几个词 / 几位博主 */
                private String filterSummary() {
                    StringBuilder builder = new StringBuilder();
                    int words = countTokens(AppSettings.getFilterKeywords(this));
                    int authors = countTokens(AppSettings.getFilterAuthors(this));
                    if (words > 0) {
                        builder.append("关键词 ").append(words).append(" 个");
                    }
                    if (authors > 0) {
                        if (builder.length() > 0) {
                            builder.append(" · ");
                        }
                        builder.append("博主 ").append(authors).append(" 位");
                    }
                    if (AppSettings.isFilterAdsEnabled(this)) {
                        if (builder.length() > 0) {
                            builder.append(" · ");
                        }
                        builder.append("推广过滤");
                    }
                    return builder.length() == 0 ? "未设置" : builder.toString();
                }

                private void refreshFilterSummary() {
                    if (this.filterSummaryView != null) {
                        this.filterSummaryView.setText(filterSummary());
                    }
                }

                /* 屏蔽关键词 / 屏蔽博主 / 过滤推广笔记，一页收完 */
                private void showFilterDialog() {
                    final Dialog dialog = new Dialog(this);
                    dialog.requestWindowFeature(1);
                    dialog.setCancelable(true);
                    dialog.setCanceledOnTouchOutside(true);

                    LinearLayout card = new LinearLayout(this);
                    card.setOrientation(1);
                    card.setPadding(dp(20), dp(20), dp(20), dp(14));
                    card.setBackground(roundedBackground(this.cardBackground, dp(20)));

                    TextView title = new TextView(this);
                    title.setText("内容过滤");
                    title.setTextColor(this.primaryText);
                    title.setTextSize(19.0f);
                    title.setTypeface(null, 1);
                    card.addView(title, new LinearLayout.LayoutParams(-1, -2));

                    TextView hint = new TextView(this);
                    hint.setText("关键词、博主、推广过滤都在这一页，保存后立即生效");
                    hint.setTextColor(this.secondaryText);
                    hint.setTextSize(12.0f);
                    hint.setLineSpacing(dp(2), 1.0f);
                    LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(-1, -2);
                    hintParams.topMargin = dp(6);
                    card.addView(hint, hintParams);

                    LinearLayout rows = new LinearLayout(this);
                    rows.setOrientation(1);
                    rows.setBackground(roundedBackground(
                            ThemeColor.withAlpha(this.primaryText, 10), dp(14)));
                    LinearLayout.LayoutParams rowsParams = new LinearLayout.LayoutParams(-1, -2);
                    rowsParams.topMargin = dp(14);
                    card.addView(rows, rowsParams);

                    final TextView liveSummary = addInfoRow(rows, "屏蔽关键词",
                            keywordSummary(), true, new View.OnClickListener() {
                                @Override // android.view.View.OnClickListener
                                public void onClick(View view) {
                                    dialog.dismiss();
                                    SettingsActivity.this.showKeywordDialog();
                                }
                            });
                    addInfoRow(rows, "屏蔽博主", authorSummary(), true,
                            new View.OnClickListener() {
                                @Override // android.view.View.OnClickListener
                                public void onClick(View view) {
                                    dialog.dismiss();
                                    SettingsActivity.this.showAuthorDialog();
                                }
                            });
                    addSwitchRow(rows, "过滤推广笔记",
                            "信息流里带广告、赞助标注的直接隐藏",
                            AppSettings.isFilterAdsEnabled(this),
                            new CompoundButton.OnCheckedChangeListener() {
                                @Override // android.widget.CompoundButton.OnCheckedChangeListener
                                public void onCheckedChanged(CompoundButton compoundButton, boolean enabled) {
                                    AppSettings.setFilterAdsEnabled(SettingsActivity.this, enabled);
                                    liveSummary.setText(filterSummary());
                                    refreshFilterSummary();
                                }
                            });

                    Button done = new Button(this);
                    done.setText("完成");
                    done.setAllCaps(false);
                    done.setTextSize(15.0f);
                    done.setTextColor(-1);
                    done.setBackground(roundedBackground(this.brandColor, dp(23)));
                    done.setStateListAnimator(null);
                    done.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            dialog.dismiss();
                        }
                    });
                    LinearLayout.LayoutParams doneParams = new LinearLayout.LayoutParams(-1, dp(44));
                    doneParams.topMargin = dp(16);
                    card.addView(done, doneParams);

                    dialog.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
                        @Override // android.content.DialogInterface.OnDismissListener
                        public void onDismiss(android.content.DialogInterface dialogInterface) {
                            refreshFilterSummary();
                        }
                    });
                    dialog.setContentView(card);
                    dialog.show();
                    Window window = dialog.getWindow();
                    if (window != null) {
                        window.setBackgroundDrawable(new ColorDrawable(0));
                        window.setLayout(Math.round(getResources().getDisplayMetrics().widthPixels * 0.92f), -2);
                    }
                }

                /* 长按设置球跳哪儿：多账号 / 笔记工具，二选一 */
                private String ballLongPressName() {
                    return AppSettings.getBallLongPressAction(this) == AppSettings.BALL_LONG_ACCOUNTS
                            ? "多账号" : "笔记工具";
                }

                private void refreshBallLongPressSummary() {
                    if (this.ballLongPressSummaryView != null) {
                        this.ballLongPressSummaryView.setText(ballLongPressName());
                    }
                }

                private void showBallLongPressDialog() {
                    final Dialog dialog = new Dialog(this);
                    dialog.requestWindowFeature(1);
                    dialog.setCancelable(true);
                    dialog.setCanceledOnTouchOutside(true);

                    LinearLayout card = new LinearLayout(this);
                    card.setOrientation(1);
                    card.setPadding(dp(20), dp(20), dp(20), dp(12));
                    card.setBackground(roundedBackground(this.cardBackground, dp(20)));

                    TextView title = new TextView(this);
                    title.setText("长按设置球打开");
                    title.setTextColor(this.primaryText);
                    title.setTextSize(19.0f);
                    title.setTypeface(null, 1);
                    card.addView(title, new LinearLayout.LayoutParams(-1, -2));

                    TextView hint = new TextView(this);
                    hint.setText("单击设置球仍然是进设置；这里只改长按那一下");
                    hint.setTextColor(this.secondaryText);
                    hint.setTextSize(12.0f);
                    LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(-1, -2);
                    hintParams.topMargin = dp(6);
                    card.addView(hint, hintParams);

                    final int[] actions = {AppSettings.BALL_LONG_ACCOUNTS,
                            AppSettings.BALL_LONG_TOOLKIT};
                    final String[] names = {"多账号", "笔记工具"};
                    final String[] descs = {"长按设置球直接打开多账号面板",
                            "长按设置球打开笔记工具（默认）"};
                    final LinearLayout[] rows = new LinearLayout[actions.length];
                    final TextView[] ticks = new TextView[actions.length];
                    for (int i = 0; i < actions.length; i++) {
                        final int index = i;
                        LinearLayout row = new LinearLayout(this);
                        row.setOrientation(0);
                        row.setGravity(16);
                        row.setMinimumHeight(dp(58));
                        row.setPadding(dp(12), dp(4), dp(12), dp(4));
                        row.setClickable(true);
                        row.setFocusable(true);
                        LinearLayout texts = new LinearLayout(this);
                        texts.setOrientation(1);
                        TextView name = new TextView(this);
                        name.setText(names[i]);
                        name.setTextColor(this.primaryText);
                        name.setTextSize(14.0f);
                        texts.addView(name, new LinearLayout.LayoutParams(-1, -2));
                        TextView desc = new TextView(this);
                        desc.setText(descs[i]);
                        desc.setTextColor(this.secondaryText);
                        desc.setTextSize(11.0f);
                        LinearLayout.LayoutParams descParams = new LinearLayout.LayoutParams(-1, -2);
                        descParams.topMargin = dp(1);
                        texts.addView(desc, descParams);
                        row.addView(texts, new LinearLayout.LayoutParams(0, -2, 1.0f));
                        TextView tick = new TextView(this);
                        tick.setText("✓");
                        tick.setTextSize(15.0f);
                        tick.setTextColor(this.brandColor);
                        row.addView(tick, new LinearLayout.LayoutParams(-2, -2));
                        row.setOnClickListener(new View.OnClickListener() {
                            @Override // android.view.View.OnClickListener
                            public void onClick(View view) {
                                Haptics.play(view.getContext(), Haptics.TAP);
                                AppSettings.setBallLongPressAction(
                                        SettingsActivity.this, actions[index]);
                                for (int k = 0; k < rows.length; k++) {
                                    paintModeRow(rows[k], ticks[k], k == index);
                                }
                                refreshBallLongPressSummary();
                                toast("长按设置球 → " + names[index]);
                                dialog.dismiss();
                            }
                        });
                        rows[i] = row;
                        ticks[i] = tick;
                        cell_add: {
                            LinearLayout.LayoutParams rowParams =
                                    new LinearLayout.LayoutParams(-1, -2);
                            if (i > 0) {
                                rowParams.topMargin = dp(6);
                            }
                            card.addView(row, rowParams);
                        }
                    }
                    for (int i = 0; i < actions.length; i++) {
                        paintModeRow(rows[i], ticks[i],
                                actions[i] == AppSettings.getBallLongPressAction(this));
                    }
                    dialog.setContentView(card);
                    dialog.show();
                    Window window = dialog.getWindow();
                    if (window != null) {
                        window.setBackgroundDrawable(new ColorDrawable(0));
                        window.setLayout(Math.round(getResources().getDisplayMetrics().widthPixels * 0.9f), -2);
                    }
                }

                private void showAppearanceDialog() {
                    final int startColor = this.brandColor;
                    final int startLogo = AppSettings.getTopLogoMode(this);

                    final Dialog dialog = new Dialog(this);
                    dialog.requestWindowFeature(1);
                    dialog.setCancelable(true);
                    dialog.setCanceledOnTouchOutside(true);

                    LinearLayout card = new LinearLayout(this);
                    card.setOrientation(1);
                    card.setPadding(dp(20), dp(20), dp(20), dp(14));
                    card.setBackground(roundedBackground(this.cardBackground, dp(20)));

                    TextView title = new TextView(this);
                    title.setText("外观与主题");
                    title.setTextColor(this.primaryText);
                    title.setTextSize(19.0f);
                    title.setTypeface(null, 1);
                    card.addView(title, new LinearLayout.LayoutParams(-1, -2));

                    TextView hint = new TextView(this);
                    hint.setText("主题色、原生主题、顶部 Logo 都在这一页，点完就生效；深浅色跟随网页");
                    hint.setTextColor(this.secondaryText);
                    hint.setTextSize(12.0f);
                    hint.setLineSpacing(dp(2), 1.0f);
                    LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(-1, -2);
                    hintParams.topMargin = dp(6);
                    card.addView(hint, hintParams);

                    /* ---------- 主题色 ---------- */
                    final TextView colorValue = addPanelLabel(card, "主题色");
                    colorValue.setText(ThemeColor.presetName(this.brandColor));

                    final TextView[] circles = new TextView[ThemeColor.PRESETS.length];
                    final TextView[] labels = new TextView[ThemeColor.PRESETS.length];
                    int perRow = 4;
                    int rows = (ThemeColor.PRESETS.length + perRow - 1) / perRow;
                    for (int r = 0; r < rows; r++) {
                        LinearLayout row = new LinearLayout(this);
                        row.setOrientation(0);
                        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(-1, -2);
                        if (r > 0) {
                            rowParams.topMargin = dp(6);
                        }
                        card.addView(row, rowParams);
                        for (int c = 0; c < perRow; c++) {
                            final int index = r * perRow + c;
                            if (index >= ThemeColor.PRESETS.length) {
                                row.addView(new View(this), new LinearLayout.LayoutParams(0, -2, 1.0f));
                                continue;
                            }
                            LinearLayout cell = new LinearLayout(this);
                            cell.setOrientation(1);
                            cell.setGravity(17);
                            cell.setPadding(0, dp(2), 0, dp(2));
                            cell.setClickable(true);
                            cell.setFocusable(true);
                            final TextView circle = new TextView(this);
                            circle.setGravity(17);
                            circle.setTextSize(15.0f);
                            final TextView label = new TextView(this);
                            label.setTextSize(11.0f);
                            LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(-2, -2);
                            labelParams.topMargin = dp(4);
                            cell.addView(circle, new LinearLayout.LayoutParams(dp(38), dp(38)));
                            cell.addView(label, labelParams);
                            cell.setOnClickListener(new View.OnClickListener() {
                                @Override // android.view.View.OnClickListener
                                public void onClick(View view) {
                                    Haptics.play(view.getContext(), Haptics.TAP);
                                    ThemeColor.setPrimary(SettingsActivity.this,
                                            ThemeColor.PRESETS[index]);
                                    SettingsActivity.this.brandColor = ThemeColor.PRESETS[index];
                                    for (int k = 0; k < circles.length; k++) {
                                        paintThemeCell(circles[k], labels[k],
                                                ThemeColor.PRESETS[k], k == index);
                                    }
                                    colorValue.setText(ThemeColor.PRESET_NAMES[index]);
                                }
                            });
                            circles[index] = circle;
                            labels[index] = label;
                            row.addView(cell, new LinearLayout.LayoutParams(0, -2, 1.0f));
                        }
                    }
                    for (int i = 0; i < circles.length; i++) {
                        paintThemeCell(circles[i], labels[i], ThemeColor.PRESETS[i],
                                ThemeColor.PRESETS[i] == this.brandColor);
                    }

                    /* 预设里没有想要的颜色时，自己去调 RGB */
                    LinearLayout customRow = new LinearLayout(this);
                    customRow.setOrientation(0);
                    customRow.setGravity(16);
                    customRow.setMinimumHeight(dp(48));
                    customRow.setPadding(dp(12), dp(6), dp(12), dp(6));
                    customRow.setBackground(roundedBackground(
                            ThemeColor.withAlpha(this.brandColor, 22), dp(14)));
                    customRow.setClickable(true);
                    customRow.setFocusable(true);
                    TextView customSwatch = new TextView(this);
                    GradientDrawable swatchShape = new GradientDrawable();
                    swatchShape.setShape(GradientDrawable.OVAL);
                    swatchShape.setColor(this.brandColor);
                    swatchShape.setStroke(dp(1), Color.argb(48, 0, 0, 0));
                    customSwatch.setBackground(swatchShape);
                    customRow.addView(customSwatch, new LinearLayout.LayoutParams(dp(22), dp(22)));
                    TextView customName = new TextView(this);
                    customName.setText("自定义颜色");
                    customName.setTextColor(this.primaryText);
                    customName.setTextSize(14.0f);
                    LinearLayout.LayoutParams customNameParams =
                            new LinearLayout.LayoutParams(0, -2, 1.0f);
                    customNameParams.leftMargin = dp(10);
                    customRow.addView(customName, customNameParams);
                    TextView customHex = new TextView(this);
                    customHex.setText(ThemeColor.toHex(this.brandColor));
                    customHex.setTextColor(this.secondaryText);
                    customHex.setTextSize(12.0f);
                    customHex.setTypeface(Typeface.MONOSPACE);
                    customRow.addView(customHex, new LinearLayout.LayoutParams(-2, -2));
                    customRow.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            suppressAppearanceRebuild = true;
                            dialog.dismiss();
                            SettingsActivity.this.showCustomColorDialog();
                        }
                    });
                    LinearLayout.LayoutParams customRowParams =
                            new LinearLayout.LayoutParams(-1, -2);
                    customRowParams.topMargin = dp(10);
                    card.addView(customRow, customRowParams);

                    /* ---------- 原生主题 ---------- */
                    LinearLayout nativeRow = new LinearLayout(this);
                    nativeRow.setOrientation(0);
                    nativeRow.setGravity(16);
                    nativeRow.setMinimumHeight(dp(52));
                    nativeRow.setPadding(dp(12), dp(4), dp(12), dp(4));
                    LinearLayout nativeTexts = new LinearLayout(this);
                    nativeTexts.setOrientation(1);
                    TextView nativeName = new TextView(this);
                    nativeName.setText("原生主题");
                    nativeName.setTextColor(this.primaryText);
                    nativeName.setTextSize(14.0f);
                    nativeTexts.addView(nativeName, new LinearLayout.LayoutParams(-1, -2));
                    TextView nativeDesc = new TextView(this);
                    nativeDesc.setText("网页不做主题色修饰，回到官方外观");
                    nativeDesc.setTextColor(this.secondaryText);
                    nativeDesc.setTextSize(11.0f);
                    LinearLayout.LayoutParams nativeDescParams =
                            new LinearLayout.LayoutParams(-1, -2);
                    nativeDescParams.topMargin = dp(1);
                    nativeTexts.addView(nativeDesc, nativeDescParams);
                    nativeRow.addView(nativeTexts, new LinearLayout.LayoutParams(0, -2, 1.0f));
                    Switch nativeSwitch = new Switch(this);
                    nativeSwitch.setChecked(AppSettings.isNativeThemeEnabled(this));
                    int[][] trackStates = {new int[]{android.R.attr.state_checked}, new int[0]};
                    nativeSwitch.setThumbTintList(new ColorStateList(trackStates,
                            new int[]{this.brandColor, Color.rgb(185, 185, 185)}));
                    nativeSwitch.setTrackTintList(new ColorStateList(trackStates,
                            new int[]{ThemeColor.withAlpha(this.brandColor, 80),
                                    Color.argb(55, 140, 140, 140)}));
                    nativeSwitch.setOnCheckedChangeListener(
                            new CompoundButton.OnCheckedChangeListener() {
                                @Override // android.widget.CompoundButton.OnCheckedChangeListener
                                public void onCheckedChanged(CompoundButton compoundButton,
                                                             boolean enabled) {
                                    Haptics.play(compoundButton.getContext(), Haptics.TAP);
                                    AppSettings.setNativeThemeEnabled(SettingsActivity.this, enabled);
                                    toast(enabled ? "已切换原生主题\n主题色与顶部 Logo 不再作用于网页"
                                            : "已恢复 Batared 主题\n自绘壳 UI 与主题色生效");
                                }
                            });
                    nativeRow.addView(nativeSwitch, new LinearLayout.LayoutParams(-2, -2));
                    LinearLayout.LayoutParams nativeRowParams =
                            new LinearLayout.LayoutParams(-1, -2);
                    nativeRowParams.topMargin = dp(8);
                    card.addView(nativeRow, nativeRowParams);

                    /* ---------- 顶部 Logo ---------- */
                    final TextView logoValue = addPanelLabel(card, "顶部 Logo");
                    logoValue.setText(AppSettings.topLogoModeName(AppSettings.getTopLogoMode(this)));

                    final int[] logoModes = {AppSettings.LOGO_MODE_WORDMARK,
                            AppSettings.LOGO_MODE_OFFICIAL_TINT,
                            AppSettings.LOGO_MODE_OFFICIAL_ORIGINAL};
                    final String[] logoLabels = {"Batared 字标", "官方 logo · 跟随主题色",
                            "官方 logo · 原色"};
                    final String[] logoDescs = {"用文字代替站点 logo，颜色跟主题色",
                            "官方图形，图形用主题色填充", "完全恢复站点原本的红色 logo"};
                    final LinearLayout[] logoRows = new LinearLayout[logoModes.length];
                    final TextView[] logoTicks = new TextView[logoModes.length];
                    for (int i = 0; i < logoModes.length; i++) {
                        final int index = i;
                        LinearLayout row = new LinearLayout(this);
                        row.setOrientation(0);
                        row.setGravity(16);
                        row.setMinimumHeight(dp(48));
                        row.setPadding(dp(12), dp(4), dp(12), dp(4));
                        row.setClickable(true);
                        row.setFocusable(true);
                        LinearLayout texts = new LinearLayout(this);
                        texts.setOrientation(1);
                        TextView name = new TextView(this);
                        name.setText(logoLabels[i]);
                        name.setTextColor(this.primaryText);
                        name.setTextSize(14.0f);
                        texts.addView(name, new LinearLayout.LayoutParams(-1, -2));
                        TextView desc = new TextView(this);
                        desc.setText(logoDescs[i]);
                        desc.setTextColor(this.secondaryText);
                        desc.setTextSize(11.0f);
                        LinearLayout.LayoutParams descParams = new LinearLayout.LayoutParams(-1, -2);
                        descParams.topMargin = dp(1);
                        texts.addView(desc, descParams);
                        row.addView(texts, new LinearLayout.LayoutParams(0, -2, 1.0f));
                        TextView tick = new TextView(this);
                        tick.setText("✓");
                        tick.setTextSize(15.0f);
                        tick.setTextColor(this.brandColor);
                        row.addView(tick, new LinearLayout.LayoutParams(-2, -2));
                        row.setOnClickListener(new View.OnClickListener() {
                            @Override // android.view.View.OnClickListener
                            public void onClick(View view) {
                                Haptics.play(view.getContext(), Haptics.TAP);
                                AppSettings.setTopLogoMode(SettingsActivity.this, logoModes[index]);
                                for (int k = 0; k < logoRows.length; k++) {
                                    paintModeRow(logoRows[k], logoTicks[k], k == index);
                                }
                                logoValue.setText(logoLabels[index]);
                            }
                        });
                        logoRows[i] = row;
                        logoTicks[i] = tick;
                        card.addView(row, new LinearLayout.LayoutParams(-1, -2));
                    }
                    int currentLogoIndex = 0;
                    for (int i = 0; i < logoModes.length; i++) {
                        if (logoModes[i] == AppSettings.getTopLogoMode(this)) {
                            currentLogoIndex = i;
                        }
                    }
                    for (int i = 0; i < logoRows.length; i++) {
                        paintModeRow(logoRows[i], logoTicks[i], i == currentLogoIndex);
                    }

                    /* ---------- 完成 ---------- */
                    Button done = new Button(this);
                    done.setText("完成");
                    done.setAllCaps(false);
                    done.setTextSize(15.0f);
                    done.setTextColor(-1);
                    done.setBackground(roundedBackground(this.brandColor, dp(23)));
                    done.setStateListAnimator(null);
                    done.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            dialog.dismiss();
                        }
                    });
                    LinearLayout.LayoutParams doneParams = new LinearLayout.LayoutParams(-1, dp(44));
                    doneParams.topMargin = dp(18);
                    card.addView(done, doneParams);

                    dialog.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
                        @Override // android.content.DialogInterface.OnDismissListener
                        public void onDismiss(android.content.DialogInterface dialogInterface) {
                            if (suppressAppearanceRebuild) {
                                suppressAppearanceRebuild = false;
                                return;
                            }
                            boolean colorChanged = SettingsActivity.this.brandColor != startColor;
                            boolean logoChanged = AppSettings.getTopLogoMode(SettingsActivity.this)
                                    != startLogo;
                            if (colorChanged) {
                                /* 换主题色要整页重画一次，摘要和配色才会一起对上 */
                                rebuildPage();
                            } else if (logoChanged) {
                                refreshAppearanceSummary();
                            }
                        }
                    });

                    ScrollView scroller = new ScrollView(this);
                    scroller.setFillViewport(false);
                    roundScroller(scroller, this.cardBackground);
                    scroller.addView(card, new ScrollView.LayoutParams(-1, -2));
                    dialog.setContentView(scroller);
                    dialog.show();
                    Window window = dialog.getWindow();
                    if (window != null) {
                        window.setBackgroundDrawable(new ColorDrawable(0));
                        window.setLayout(Math.round(getResources().getDisplayMetrics().widthPixels * 0.92f),
                                Math.round(getResources().getDisplayMetrics().heightPixels * 0.86f));
                    }
                }

                /* 三选一行（顶部 Logo 用）：选中行铺一层主题色浅底 + 右侧勾 */
                private void paintModeRow(LinearLayout row, TextView tick, boolean selected) {
                    row.setBackground(selected
                            ? roundedBackground(ThemeColor.withAlpha(this.brandColor, 26), dp(12))
                            : null);
                    tick.setVisibility(selected ? View.VISIBLE : View.INVISIBLE);
                }

                /* 护眼模式：开关 + 强度 + 颜色都在一个面板里，改一项立刻能看到 */
                private void showEyeCareDialog() {
                    final Dialog dialog = new Dialog(this);
                    dialog.requestWindowFeature(1);
                    dialog.setCancelable(true);
                    dialog.setCanceledOnTouchOutside(true);

                    LinearLayout card = new LinearLayout(this);
                    card.setOrientation(1);
                    card.setPadding(dp(20), dp(20), dp(20), dp(14));
                    card.setBackground(roundedBackground(this.cardBackground, dp(20)));

                    TextView title = new TextView(this);
                    title.setText("护眼模式");
                    title.setTextColor(this.primaryText);
                    title.setTextSize(19.0f);
                    title.setTypeface(null, 1);
                    card.addView(title, new LinearLayout.LayoutParams(-1, -2));

                    TextView hint = new TextView(this);
                    hint.setText("整屏盖一层护眼色，网页和界面同时生效；强度和颜色都在这里调");
                    hint.setTextColor(this.secondaryText);
                    hint.setTextSize(12.0f);
                    hint.setLineSpacing(dp(2), 1.0f);
                    LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(-1, -2);
                    hintParams.topMargin = dp(6);
                    card.addView(hint, hintParams);

                    /* 开关 */
                    LinearLayout switchRow = new LinearLayout(this);
                    switchRow.setOrientation(0);
                    switchRow.setGravity(16);
                    switchRow.setMinimumHeight(dp(52));
                    switchRow.setPadding(dp(12), dp(4), dp(12), dp(4));
                    TextView switchName = new TextView(this);
                    switchName.setText("开启护眼模式");
                    switchName.setTextColor(this.primaryText);
                    switchName.setTextSize(14.0f);
                    switchRow.addView(switchName, new LinearLayout.LayoutParams(0, -2, 1.0f));
                    final Switch toggle = new Switch(this);
                    toggle.setChecked(AppSettings.isEyeCareEnabled(this));
                    int[][] states = {new int[]{android.R.attr.state_checked}, new int[0]};
                    toggle.setThumbTintList(new ColorStateList(states,
                            new int[]{this.brandColor, Color.rgb(185, 185, 185)}));
                    toggle.setTrackTintList(new ColorStateList(states,
                            new int[]{ThemeColor.withAlpha(this.brandColor, 80),
                                    Color.argb(55, 140, 140, 140)}));
                    toggle.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                        @Override // android.widget.CompoundButton.OnCheckedChangeListener
                        public void onCheckedChanged(CompoundButton compoundButton, boolean enabled) {
                            Haptics.play(compoundButton.getContext(), Haptics.TAP);
                            AppSettings.setEyeCareEnabled(SettingsActivity.this, enabled);
                            appEyeCare();
                            refreshEyeCareSummary();
                        }
                    });
                    switchRow.addView(toggle, new LinearLayout.LayoutParams(-2, -2));
                    LinearLayout.LayoutParams switchRowParams =
                            new LinearLayout.LayoutParams(-1, -2);
                    switchRowParams.topMargin = dp(10);
                    card.addView(switchRow, switchRowParams);

                    /* 强度 */
                    final TextView strengthValue = addPanelLabel(card, "强度");
                    strengthValue.setText(AppSettings.eyeCareStrengthName(this));
                    SeekBar bar = new SeekBar(this);
                    bar.setMax(55);
                    bar.setProgress(AppSettings.getEyeCareStrength(this) - 5);
                    bar.setProgressTintList(ColorStateList.valueOf(this.brandColor));
                    bar.setThumbTintList(ColorStateList.valueOf(this.brandColor));
                    bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                        @Override // android.widget.SeekBar.OnSeekBarChangeListener
                        public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                            int percent = progress + 5;
                            AppSettings.setEyeCareStrength(SettingsActivity.this, percent);
                            strengthValue.setText(percent + "%");
                            appEyeCare();
                            refreshEyeCareSummary();
                        }

                        @Override // android.widget.SeekBar.OnSeekBarChangeListener
                        public void onStartTrackingTouch(SeekBar seekBar) {
                        }

                        @Override // android.widget.SeekBar.OnSeekBarChangeListener
                        public void onStopTrackingTouch(SeekBar seekBar) {
                        }
                    });
                    card.addView(bar, new LinearLayout.LayoutParams(-1, dp(36)));

                    /* 颜色 */
                    final TextView colorValue = addPanelLabel(card, "颜色");
                    colorValue.setText(AppSettings.eyeCareColorName(this));
                    final View[] swatches = new View[AppSettings.EYE_CARE_PRESETS.length];
                    LinearLayout presetRow = new LinearLayout(this);
                    presetRow.setOrientation(0);
                    for (int i = 0; i < AppSettings.EYE_CARE_PRESETS.length; i++) {
                        final int preset = AppSettings.EYE_CARE_PRESETS[i];
                        final int presetIndex = i;
                        final View swatch = new View(this);
                        swatch.setBackground(swatchBackground(preset,
                                (preset & 0x00FFFFFF)
                                        == (AppSettings.getEyeCareColor(this) & 0x00FFFFFF)));
                        LinearLayout.LayoutParams swatchParams =
                                new LinearLayout.LayoutParams(0, dp(40), 1.0f);
                        if (i > 0) {
                            swatchParams.leftMargin = dp(8);
                        }
                        swatch.setClickable(true);
                        swatch.setOnClickListener(new View.OnClickListener() {
                            @Override // android.view.View.OnClickListener
                            public void onClick(View view) {
                                Haptics.play(view.getContext(), Haptics.TAP);
                                AppSettings.setEyeCareColor(SettingsActivity.this, preset);
                                refreshSwatches(swatches, preset);
                                colorValue.setText(
                                        AppSettings.EYE_CARE_PRESET_NAMES[presetIndex]);
                                appEyeCare();
                                refreshEyeCareSummary();
                            }
                        });
                        swatches[i] = swatch;
                        presetRow.addView(swatch, swatchParams);
                    }
                    card.addView(presetRow, new LinearLayout.LayoutParams(-1, -2));

                    TextView customColor = new TextView(this);
                    customColor.setText("自定义颜色（色相 / 饱和度 / 明度）");
                    customColor.setTextColor(this.brandColor);
                    customColor.setTextSize(13.0f);
                    customColor.setPadding(dp(2), dp(12), dp(2), dp(2));
                    customColor.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            dialog.dismiss();
                            SettingsActivity.this.showEyeCareColorDialog();
                        }
                    });
                    card.addView(customColor, new LinearLayout.LayoutParams(-1, -2));

                    Button done = new Button(this);
                    done.setText("完成");
                    done.setAllCaps(false);
                    done.setTextSize(15.0f);
                    done.setTextColor(-1);
                    done.setBackground(roundedBackground(this.brandColor, dp(23)));
                    done.setStateListAnimator(null);
                    done.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            dialog.dismiss();
                        }
                    });
                    LinearLayout.LayoutParams doneParams = new LinearLayout.LayoutParams(-1, dp(44));
                    doneParams.topMargin = dp(16);
                    card.addView(done, doneParams);

                    dialog.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
                        @Override // android.content.DialogInterface.OnDismissListener
                        public void onDismiss(android.content.DialogInterface dialogInterface) {
                            appEyeCare();
                            refreshEyeCareSummary();
                        }
                    });

                    dialog.setContentView(card);
                    dialog.show();
                    Window window = dialog.getWindow();
                    if (window != null) {
                        window.setBackgroundDrawable(new ColorDrawable(0));
                        window.setLayout(Math.round(getResources().getDisplayMetrics().widthPixels * 0.92f), -2);
                    }
                }

                /* 护眼行：左边标题+摘要可点开面板，右边开关只负责快速开关 */
                private void addEyeCareRow(LinearLayout card) {
                    if (card.getChildCount() > 0) {
                        View divider = new View(this);
                        divider.setBackgroundColor(this.dividerColor);
                        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(1));
                        lp.leftMargin = dp(16);
                        lp.rightMargin = dp(16);
                        card.addView(divider, lp);
                    }
                    LinearLayout row = new LinearLayout(this);
                    row.setOrientation(0);
                    row.setGravity(16);
                    row.setMinimumHeight(dp(56));
                    row.setPadding(dp(16), 0, dp(12), 0);

                    LinearLayout texts = new LinearLayout(this);
                    texts.setOrientation(1);
                    texts.setPadding(0, dp(8), 0, dp(8));
                    texts.setClickable(true);
                    texts.setFocusable(true);
                    TextView name = new TextView(this);
                    name.setText("护眼模式");
                    name.setTextColor(this.primaryText);
                    name.setTextSize(15.0f);
                    texts.addView(name, new LinearLayout.LayoutParams(-1, -2));
                    this.eyeCareSummaryView = new TextView(this);
                    this.eyeCareSummaryView.setText(eyeCareSummary());
                    this.eyeCareSummaryView.setTextColor(this.secondaryText);
                    this.eyeCareSummaryView.setTextSize(12.0f);
                    this.eyeCareSummaryView.setMaxLines(1);
                    this.eyeCareSummaryView.setEllipsize(TextUtils.TruncateAt.END);
                    LinearLayout.LayoutParams subParams = new LinearLayout.LayoutParams(-1, -2);
                    subParams.topMargin = dp(2);
                    texts.addView(this.eyeCareSummaryView, subParams);
                    texts.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            Haptics.play(view.getContext(), Haptics.TAP);
                            showEyeCareDialog();
                        }
                    });
                    row.addView(texts, new LinearLayout.LayoutParams(0, -2, 1.0f));

                    Switch toggle = new Switch(this);
                    toggle.setChecked(AppSettings.isEyeCareEnabled(this));
                    int[][] states = {new int[]{android.R.attr.state_checked}, new int[0]};
                    toggle.setThumbTintList(new ColorStateList(states,
                            new int[]{this.brandColor, Color.rgb(185, 185, 185)}));
                    toggle.setTrackTintList(new ColorStateList(states,
                            new int[]{ThemeColor.withAlpha(this.brandColor, 80),
                                    Color.argb(55, 140, 140, 140)}));
                    toggle.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                        @Override // android.widget.CompoundButton.OnCheckedChangeListener
                        public void onCheckedChanged(CompoundButton compoundButton, boolean enabled) {
                            Haptics.play(compoundButton.getContext(), Haptics.TAP);
                            AppSettings.setEyeCareEnabled(SettingsActivity.this, enabled);
                            appEyeCare();
                            refreshEyeCareSummary();
                        }
                    });
                    row.addView(toggle, new LinearLayout.LayoutParams(-2, -2));
                    card.addView(row, new LinearLayout.LayoutParams(-1, -2));
                }

/* 1168 */      private GradientDrawable roundedBackground(int i, int i2) {
/* 1169 */          GradientDrawable gradientDrawable = new GradientDrawable();
/* 1170 */          gradientDrawable.setColor(i);
/* 1171 */          gradientDrawable.setCornerRadius(i2);
/* 1172 */          return gradientDrawable;
                }

/* 1175 */      private int dp(int i) {
/* 1176 */          return Math.round(i * getResources().getDisplayMetrics().density);
                }
            }
