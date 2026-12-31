package com.aipromptmifi.promptlibrary;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.ads.interstitial.InterstitialAd;
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class MainActivity extends Activity {
    static final int BLACK = Color.parseColor("#050505");
    static final int CARD = Color.parseColor("#14110A");
    static final int GOLD = Color.parseColor("#E9C766");
    static final int GOLD_DARK = Color.parseColor("#8A6D2F");
    static final int CREAM = Color.parseColor("#F7EAD0");
    static final int MUTED = Color.parseColor("#B8A888");

    private LinearLayout listBox;
    private LinearLayout homePanel;
    private LinearLayout detailPanel;
    private LinearLayout chipRow;
    private EditText searchBox;
    private TextView detailTitle, detailCategory, detailBody, countLabel;
    private Button detailFavBtn;
    private String selectedCategory = "All";
    private int selectedIndex = -1;
    private SharedPreferences prefs;
    private AdView adView;
    private InterstitialAd interstitial;
    private int detailOpens = 0;
    private long lastInterstitialAt = 0;

    int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density + 0.5f); }

    GradientDrawable bg(int fill, int stroke, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(radiusDp));
        if (stroke != 0) g.setStroke(dp(1), stroke);
        return g;
    }

    TextView tv(String text, float size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    Button goldButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(BLACK);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setBackground(bg(GOLD, 0, 14));
        b.setAllCaps(false);
        return b;
    }

    Button outlineButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(GOLD);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setBackground(bg(Color.TRANSPARENT, GOLD_DARK, 14));
        b.setAllCaps(false);
        return b;
    }

    Set<String> favourites() {
        return new HashSet<>(prefs.getStringSet("favourites", new HashSet<>()));
    }

    boolean isFav(int i) { return favourites().contains(String.valueOf(i)); }

    void toggleFav(int i) {
        Set<String> f = favourites();
        if (f.contains(String.valueOf(i))) f.remove(String.valueOf(i));
        else f.add(String.valueOf(i));
        prefs.edit().putStringSet("favourites", f).apply();
    }

    List<String> categories() {
        List<String> cats = new ArrayList<>();
        cats.add("All");
        cats.add("Favourites");
        for (String[] p : Prompts.DATA) if (!cats.contains(p[0])) cats.add(p[0]);
        return cats;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences("mifi_prompt_library", MODE_PRIVATE);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(BLACK);

        LinearLayout main = new LinearLayout(this);
        main.setOrientation(LinearLayout.VERTICAL);
        root.addView(main, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        homePanel = buildHome();
        detailPanel = buildDetail();
        detailPanel.setVisibility(View.GONE);
        main.addView(homePanel, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        main.addView(detailPanel, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // Banner created in code (never XML) so the ad unit ID comes from BuildConfig.
        FrameLayout adContainer = new FrameLayout(this);
        adContainer.setBackgroundColor(BLACK);
        main.addView(adContainer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout splash = buildSplash();
        root.addView(splash, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        setContentView(root);

        splash.setAlpha(0f);
        splash.animate().alpha(1f).setDuration(450).start();
        new Handler(Looper.getMainLooper()).postDelayed(() ->
                splash.animate().alpha(0f).setDuration(400)
                        .withEndAction(() -> root.removeView(splash)).start(), 1800);

        MobileAds.initialize(this, status -> { });
        adView = new AdView(this);
        adView.setAdSize(AdSize.BANNER);
        adView.setAdUnitId(BuildConfig.ADMOB_BANNER_ID);
        FrameLayout.LayoutParams adLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        adLp.gravity = Gravity.CENTER_HORIZONTAL;
        adContainer.addView(adView, adLp);
        adView.loadAd(new AdRequest.Builder().build());
        loadInterstitial();

        buildChips();
        refreshList();
    }

    LinearLayout buildSplash() {
        LinearLayout s = new LinearLayout(this);
        s.setOrientation(LinearLayout.VERTICAL);
        s.setGravity(Gravity.CENTER);
        s.setBackgroundColor(BLACK);
        TextView orb = tv("M", 54, GOLD, true);
        orb.setGravity(Gravity.CENTER);
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(Color.parseColor("#171208"));
        circle.setStroke(dp(2), GOLD);
        orb.setBackground(circle);
        LinearLayout.LayoutParams orbLp = new LinearLayout.LayoutParams(dp(120), dp(120));
        orbLp.bottomMargin = dp(20);
        s.addView(orb, orbLp);
        orb.setScaleX(0.6f); orb.setScaleY(0.6f);
        orb.animate().scaleX(1f).scaleY(1f).setDuration(700).start();
        TextView name = tv("Mifi Prompt Library", 27, CREAM, true);
        name.setGravity(Gravity.CENTER);
        s.addView(name);
        TextView tag = tv("VIP  •  PREMIUM PROMPTS  •  OFFLINE", 12, GOLD, true);
        tag.setGravity(Gravity.CENTER);
        tag.setPadding(0, dp(8), 0, 0);
        s.addView(tag);
        return s;
    }

    LinearLayout buildHome() {
        LinearLayout home = new LinearLayout(this);
        home.setOrientation(LinearLayout.VERTICAL);
        home.setPadding(dp(18), dp(18), dp(18), dp(8));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView orb = tv("M", 24, GOLD, true);
        orb.setGravity(Gravity.CENTER);
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(Color.parseColor("#171208"));
        circle.setStroke(dp(2), GOLD);
        orb.setBackground(circle);
        header.addView(orb, new LinearLayout.LayoutParams(dp(54), dp(54)));
        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(dp(14), 0, 0, 0);
        titles.addView(tv("Mifi Prompt Library", 23, CREAM, true));
        titles.addView(tv("Copy. Paste. Create. Works offline.", 13, MUTED, false));
        header.addView(titles);
        home.addView(header);

        searchBox = new EditText(this);
        searchBox.setHint("Search prompts…");
        searchBox.setHintTextColor(MUTED);
        searchBox.setTextColor(CREAM);
        searchBox.setSingleLine(true);
        searchBox.setBackground(bg(CARD, GOLD_DARK, 16));
        searchBox.setPadding(dp(16), dp(13), dp(16), dp(13));
        LinearLayout.LayoutParams searchLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        searchLp.topMargin = dp(16);
        home.addView(searchBox, searchLp);
        searchBox.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) { refreshList(); }
            public void afterTextChanged(Editable s) { }
        });

        HorizontalScrollView chipScroll = new HorizontalScrollView(this);
        chipScroll.setHorizontalScrollBarEnabled(false);
        chipRow = new LinearLayout(this);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        chipRow.setPadding(0, dp(14), 0, dp(6));
        chipScroll.addView(chipRow);
        home.addView(chipScroll);

        countLabel = tv("", 12, MUTED, false);
        countLabel.setPadding(dp(2), dp(6), 0, dp(8));
        home.addView(countLabel);

        ScrollView scroll = new ScrollView(this);
        listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(listBox);
        home.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return home;
    }

    void buildChips() {
        chipRow.removeAllViews();
        for (String cat : categories()) {
            Button chip = new Button(this);
            chip.setText(cat);
            chip.setAllCaps(false);
            chip.setTextSize(13);
            boolean active = cat.equals(selectedCategory);
            chip.setTextColor(active ? BLACK : GOLD);
            chip.setTypeface(Typeface.DEFAULT_BOLD);
            chip.setBackground(bg(active ? GOLD : Color.TRANSPARENT, GOLD_DARK, 20));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = dp(8);
            chip.setOnClickListener(v -> {
                selectedCategory = cat;
                buildChips();
                refreshList();
            });
            chipRow.addView(chip, lp);
        }
    }

    void refreshList() {
        if (listBox == null) return;
        listBox.removeAllViews();
        String q = searchBox == null ? "" : searchBox.getText().toString().trim().toLowerCase();
        int shown = 0;
        for (int i = 0; i < Prompts.DATA.length; i++) {
            String[] p = Prompts.DATA[i];
            if (selectedCategory.equals("Favourites") && !isFav(i)) continue;
            if (!selectedCategory.equals("All") && !selectedCategory.equals("Favourites")
                    && !p[0].equals(selectedCategory)) continue;
            if (!q.isEmpty() && !(p[0] + " " + p[1] + " " + p[2]).toLowerCase().contains(q)) continue;
            shown++;
            listBox.addView(promptCard(i));
        }
        countLabel.setText(shown + (shown == 1 ? " prompt" : " prompts")
                + "  •  tap a card to open, copy and create");
        if (shown == 0) {
            TextView empty = tv(selectedCategory.equals("Favourites")
                    ? "No favourites yet.\nTap the star on any prompt to save it here."
                    : "No prompts match your search.", 15, MUTED, false);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(20), dp(50), dp(20), dp(20));
            listBox.addView(empty);
        }
    }

    View promptCard(final int index) {
        String[] p = Prompts.DATA[index];
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(bg(CARD, Color.parseColor("#3A2E14"), 18));
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(12);
        card.setLayoutParams(lp);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView cat = tv(p[0].toUpperCase(), 11, GOLD, true);
        top.addView(cat, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView star = tv(isFav(index) ? "★" : "☆", 24, GOLD, true);
        star.setPadding(dp(10), 0, dp(2), 0);
        star.setOnClickListener(v -> {
            toggleFav(index);
            refreshList();
            Toast.makeText(this, isFav(index) ? "Saved to favourites" : "Removed from favourites",
                    Toast.LENGTH_SHORT).show();
        });
        top.addView(star);
        card.addView(top);

        card.addView(tv(p[1], 18, CREAM, true));
        String preview = p[2].length() > 130 ? p[2].substring(0, 130).trim() + "…" : p[2];
        TextView prev = tv(preview, 13, MUTED, false);
        prev.setPadding(0, dp(6), 0, 0);
        card.addView(prev);

        card.setOnClickListener(v -> openDetail(index));
        return card;
    }

    LinearLayout buildDetail() {
        LinearLayout detail = new LinearLayout(this);
        detail.setOrientation(LinearLayout.VERTICAL);
        detail.setPadding(dp(18), dp(18), dp(18), dp(10));

        Button back = outlineButton("←  All prompts");
        back.setOnClickListener(v -> showHome());
        LinearLayout.LayoutParams backLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        backLp.bottomMargin = dp(14);
        detail.addView(back, backLp);

        detailCategory = tv("", 12, GOLD, true);
        detail.addView(detailCategory);
        detailTitle = tv("", 25, CREAM, true);
        detailTitle.setPadding(0, dp(4), 0, dp(12));
        detail.addView(detailTitle);

        ScrollView scroll = new ScrollView(this);
        LinearLayout bodyCard = new LinearLayout(this);
        bodyCard.setOrientation(LinearLayout.VERTICAL);
        bodyCard.setBackground(bg(CARD, Color.parseColor("#3A2E14"), 18));
        bodyCard.setPadding(dp(18), dp(18), dp(18), dp(18));
        detailBody = tv("", 16, CREAM, false);
        detailBody.setLineSpacing(dp(4), 1.15f);
        detailBody.setTextIsSelectable(true);
        bodyCard.addView(detailBody);
        TextView hint = tv("Tip: replace the [bracketed parts] with your own details before using the prompt.",
                12, MUTED, false);
        hint.setPadding(0, dp(16), 0, 0);
        bodyCard.addView(hint);
        scroll.addView(bodyCard);
        detail.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        Button copy = goldButton("Copy Prompt");
        copy.setTextSize(16);
        copy.setOnClickListener(v -> copySelected());
        LinearLayout.LayoutParams copyLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(54));
        copyLp.topMargin = dp(14);
        detail.addView(copy, copyLp);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        detailFavBtn = outlineButton("☆ Favourite");
        detailFavBtn.setOnClickListener(v -> {
            if (selectedIndex >= 0) {
                toggleFav(selectedIndex);
                updateDetailFav();
                refreshList();
            }
        });
        Button share = outlineButton("Share");
        share.setOnClickListener(v -> shareSelected());
        LinearLayout.LayoutParams half = new LinearLayout.LayoutParams(0, dp(50), 1f);
        half.topMargin = dp(10);
        half.rightMargin = dp(6);
        row.addView(detailFavBtn, half);
        LinearLayout.LayoutParams half2 = new LinearLayout.LayoutParams(0, dp(50), 1f);
        half2.topMargin = dp(10);
        half2.leftMargin = dp(6);
        row.addView(share, half2);
        detail.addView(row);
        return detail;
    }

    void updateDetailFav() {
        detailFavBtn.setText(selectedIndex >= 0 && isFav(selectedIndex)
                ? "★ Favourited" : "☆ Favourite");
    }

    void openDetail(int index) {
        selectedIndex = index;
        String[] p = Prompts.DATA[index];
        detailCategory.setText(p[0].toUpperCase());
        detailTitle.setText(p[1]);
        detailBody.setText(p[2]);
        updateDetailFav();
        homePanel.setVisibility(View.GONE);
        detailPanel.setVisibility(View.VISIBLE);
        detailOpens++;
        maybeShowInterstitial();
    }

    void showHome() {
        detailPanel.setVisibility(View.GONE);
        homePanel.setVisibility(View.VISIBLE);
        refreshList();
    }

    void copySelected() {
        if (selectedIndex < 0) return;
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        cm.setPrimaryClip(ClipData.newPlainText("Mifi Prompt", Prompts.DATA[selectedIndex][2]));
        Toast.makeText(this, "Prompt copied — paste it anywhere", Toast.LENGTH_SHORT).show();
    }

    void shareSelected() {
        if (selectedIndex < 0) return;
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, Prompts.DATA[selectedIndex][1]);
        send.putExtra(Intent.EXTRA_TEXT, Prompts.DATA[selectedIndex][2]);
        startActivity(Intent.createChooser(send, "Share prompt"));
    }

    void loadInterstitial() {
        InterstitialAd.load(this, BuildConfig.ADMOB_INTERSTITIAL_ID,
                new AdRequest.Builder().build(), new InterstitialAdLoadCallback() {
                    @Override
                    public void onAdLoaded(InterstitialAd ad) { interstitial = ad; }
                });
    }

    void maybeShowInterstitial() {
        long now = System.currentTimeMillis();
        if (detailOpens >= 4 && interstitial != null && now - lastInterstitialAt > 90000) {
            detailOpens = 0;
            lastInterstitialAt = now;
            interstitial.show(this);
            interstitial = null;
            loadInterstitial();
        }
    }

    @Override
    public void onBackPressed() {
        if (detailPanel.getVisibility() == View.VISIBLE) showHome();
        else super.onBackPressed();
    }

    @Override
    protected void onPause() {
        if (adView != null) adView.pause();
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (adView != null) adView.resume();
    }

    @Override
    protected void onDestroy() {
        if (adView != null) adView.destroy();
        super.onDestroy();
    }
}
