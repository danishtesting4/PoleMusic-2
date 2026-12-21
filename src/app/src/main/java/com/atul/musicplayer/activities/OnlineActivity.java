// SPDX-License-Identifier: GPL-3.0-or-later
package com.atul.musicplayer.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

import com.atul.musicplayer.MPPreferences;
import com.atul.musicplayer.R;
import com.atul.musicplayer.helper.ThemeHelper;
import com.atul.musicplayer.helper.SavedOnline;
import com.atul.musicplayer.helper.Playlists;
import android.widget.Toast;
import com.atul.musicplayer.model.Music;
import com.atul.musicplayer.online.OnlineMusic;
import com.bumptech.glide.Glide;
import org.schabi.newpipe.extractor.InfoItem;
import org.schabi.newpipe.extractor.stream.StreamInfoItem;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/** Native online search. Playback is delegated back to the shared player service. */
public class OnlineActivity extends AppCompatActivity {
    private final ExecutorService worker = Executors.newFixedThreadPool(2);
    private final Handler main = new Handler(Looper.getMainLooper());
    private final AtomicInteger requestId = new AtomicInteger();
    private EditText searchInput;
    private LinearLayout results;
    private TextView status;
    private Button songsButton, artistsButton;
    private boolean artists;
    private boolean destroyed;
    private int dp(int n) { return (int) (n * getResources().getDisplayMetrics().density + .5f); }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setTheme(ThemeHelper.getTheme(MPPreferences.getTheme(this)));
        AppCompatDelegate.setDefaultNightMode(MPPreferences.getThemeMode(this));
        buildView();
        String query = getIntent().getStringExtra("query");
        if (query != null && !query.trim().isEmpty()) { searchInput.setText(query); search(); }
    }
    private TextView text(String value, int size) {
        TextView view = new TextView(this); view.setText(value); view.setTextSize(size);
        view.setTextColor(getResources().getColor(R.color.colorTextHigh)); return view;
    }
    private void buildView() {
        setContentView(R.layout.activity_online);
        com.google.android.material.appbar.MaterialToolbar toolbar = findViewById(R.id.online_toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
        searchInput = findViewById(R.id.online_query);
        results = findViewById(R.id.online_results);
        status = findViewById(R.id.online_status);
        songsButton = findViewById(R.id.online_songs);
        artistsButton = findViewById(R.id.online_artists);
        searchInput.setOnEditorActionListener((v, action, event) -> { if (action == EditorInfo.IME_ACTION_SEARCH) { search(); return true; } return false; });
        findViewById(R.id.online_submit).setOnClickListener(v -> search());
        songsButton.setOnClickListener(v -> { artists = false; updateTabs(); search(); });
        artistsButton.setOnClickListener(v -> { artists = true; updateTabs(); search(); });
        updateTabs();
    }
    private void updateTabs() { songsButton.setAlpha(artists ? .58f : 1f); artistsButton.setAlpha(artists ? 1f : .58f); songsButton.setSelected(!artists); artistsButton.setSelected(artists); }
    private void search() {
        String query = searchInput.getText().toString().trim(); int id = requestId.incrementAndGet(); results.removeAllViews();
        if (query.isEmpty()) { status.setText("Search for a song or artist."); return; }
        if (query.length() > 160) { status.setText("Please use a shorter search."); return; }
        boolean searchArtists = artists; status.setText("Searching…");
        worker.execute(() -> {
            try {
                List<InfoItem> items = OnlineMusic.search(query, searchArtists);
                main.post(() -> { if (!destroyed && id == requestId.get()) render(items, searchArtists); });
            } catch (Exception e) {
                main.post(() -> { if (!destroyed && id == requestId.get()) status.setText("Search unavailable. Check your connection or try again later."); });
            }
        });
    }
    private void render(List<InfoItem> items, boolean isArtist) {
        results.removeAllViews();
        if (items.isEmpty()) { status.setText("No results. Try another search."); return; }
        status.setText(isArtist ? "Artists and channels · tap to search songs" : "Songs · tap for playback options");
        ArrayList<Music> tracks = new ArrayList<>();
        if (!isArtist) for (InfoItem item : items) if (item instanceof StreamInfoItem) tracks.add(OnlineMusic.toMusic((StreamInfoItem) item));
        for (InfoItem item : items) {
            LinearLayout row = new LinearLayout(this); row.setGravity(Gravity.CENTER_VERTICAL); row.setPadding(0, dp(7), 0, dp(7));
            row.setBackgroundResource(android.R.drawable.list_selector_background); row.setClickable(true); row.setFocusable(true);
            com.google.android.material.card.MaterialCardView cover = new com.google.android.material.card.MaterialCardView(this);
            cover.setRadius(dp(7)); cover.setCardElevation(0);
            ImageView art = new ImageView(this); art.setScaleType(ImageView.ScaleType.CENTER_CROP);
            cover.addView(art, new android.view.ViewGroup.LayoutParams(-1, -1)); row.addView(cover, new LinearLayout.LayoutParams(dp(54), dp(54)));
            String image = item.getThumbnails().isEmpty() ? "" : item.getThumbnails().get(0).getUrl();
            Glide.with(this).load(image).placeholder(R.drawable.ic_album_art).error(R.drawable.ic_album_art).into(art);
            LinearLayout labels = new LinearLayout(this); labels.setOrientation(LinearLayout.VERTICAL); labels.setPadding(dp(12), 0, 0, 0);
            TextView title = text(item.getName(), 16); title.setTypeface(null, android.graphics.Typeface.BOLD); title.setMaxLines(1); labels.addView(title);
            String artist = item instanceof StreamInfoItem ? ((StreamInfoItem) item).getUploaderName() : "Artist or channel";
            TextView subtitle = text(artist == null ? "" : artist, 13); subtitle.setTextColor(getResources().getColor(R.color.colorTextLow)); subtitle.setMaxLines(1); labels.addView(subtitle);
            row.addView(labels, new LinearLayout.LayoutParams(0, -2, 1));
            row.setOnClickListener(v -> {
                if (isArtist) { searchInput.setText(item.getName()); artists = false; updateTabs(); search(); }
                else if (item instanceof StreamInfoItem) {
                    Music selected = OnlineMusic.toMusic((StreamInfoItem) item);
                    new AlertDialog.Builder(this).setTitle(selected.title).setItems(new String[]{"Play now", "Add to queue", SavedOnline.contains(this, selected.absolutePath) ? "Remove from saved" : "Save song", "Add to playlist"}, (d, which) -> {
                        if (which == 3) { Playlists.addSong(this, selected); return; }
                        if (which == 2) {
                            boolean wasSaved = SavedOnline.contains(this, selected.absolutePath);
                            SavedOnline.toggle(this, selected);
                            Toast.makeText(this, wasSaved ? "Removed from saved" : "Saved for later", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        Intent data = new Intent();
                        ArrayList<Music> selectedTracks = new ArrayList<>();
                        if (which == 0) {
                            int index = -1;
                            for (int i = 0; i < tracks.size(); i++) if (tracks.get(i).absolutePath.equals(selected.absolutePath)) { index = i; break; }
                            if (index >= 0) selectedTracks.addAll(tracks.subList(index, tracks.size())); else selectedTracks.add(selected);
                        } else selectedTracks.add(selected);
                        data.putParcelableArrayListExtra("tracks", selectedTracks); data.putExtra("enqueue", which == 1);
                        setResult(RESULT_OK, data); finish();
                    }).show();
                }
            });
            results.addView(row);
        }
    }
    @Override protected void onDestroy() { destroyed = true; requestId.incrementAndGet(); worker.shutdownNow(); main.removeCallbacksAndMessages(null); super.onDestroy(); }
}
