package com.atul.musicplayer.activities;

import android.content.Context;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.atul.musicplayer.model.Music;
import com.atul.musicplayer.R;
import com.atul.musicplayer.helper.Motion;
import com.atul.musicplayer.player.PlayerManager;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Line-synced LRCLIB lyrics. No timestamps are fabricated for plain lyrics. */
public class LyricsDialog extends BottomSheetDialog {
    private static final Pattern TIMESTAMP = Pattern.compile("\\[(\\d+):(\\d+(?:\\.\\d+)?)\\]");
    private final Handler main = new Handler(Looper.getMainLooper());
    private final PlayerManager player;
    private final Music song;
    private final LinearLayout content;
    private final ScrollView scroll;
    private final List<Line> lines = new ArrayList<>();
    private int active = -1;
    private volatile boolean closed;

    private static class Line {
        final int timeMs;
        final String text;
        TextView view;
        Line(int timeMs, String text) { this.timeMs = timeMs; this.text = text; }
    }

    public LyricsDialog(@NonNull Context context, PlayerManager player) {
        super(context);
        this.player = player;
        this.song = player.getCurrentMusic();
        scroll = new ScrollView(context);
        scroll.setBackgroundColor(androidx.core.content.ContextCompat.getColor(context, R.color.windowBackground));
        content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(24);
        content.setPadding(pad, pad, pad, pad * 2);
        scroll.addView(content);
        setContentView(scroll);
        setOnDismissListener(d -> { closed = true; main.removeCallbacksAndMessages(null); });
        message("Lyrics", 24);
        message("Looking up lyrics on LRCLIB…", 16);
        if (song != null) new Thread(this::loadLyrics, "lyrics-lookup").start();
    }

    private int dp(int value) { return (int) (value * getContext().getResources().getDisplayMetrics().density + .5f); }
    private TextView message(String text, int size) {
        TextView view = new TextView(getContext());
        view.setTextColor(androidx.core.content.ContextCompat.getColor(getContext(), R.color.colorTextHigh));
        view.setText(text); view.setTextSize(size); view.setPadding(0, dp(10), 0, dp(10));
        content.addView(view);
        return view;
    }

    private void loadLyrics() {
        HttpURLConnection connection = null;
        String synced = null, plain = null, error = null;
        try {
            Uri uri = Uri.parse("https://lrclib.net/api/get").buildUpon()
                    .appendQueryParameter("track_name", song.title)
                    .appendQueryParameter("artist_name", song.artist)
                    .appendQueryParameter("album_name", song.album)
                    .appendQueryParameter("duration", String.valueOf(song.duration / 1000)).build();
            connection = (HttpURLConnection) new URL(uri.toString()).openConnection();
            connection.setConnectTimeout(10000); connection.setReadTimeout(10000);
            connection.setRequestProperty("User-Agent", "MusicPlayerLiteFork/1.0");
            if (connection.getResponseCode() == 404) {
                error = "No lyrics found for this track.";
            } else if (connection.getResponseCode() != 200) {
                error = "Lyrics service unavailable. Try again later.";
            } else {
                StringBuilder body = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null && body.length() < 500000) body.append(line);
                }
                JSONObject json = new JSONObject(body.toString());
                synced = json.optString("syncedLyrics", "");
                plain = json.optString("plainLyrics", "");
                if (json.optBoolean("instrumental")) error = "This track is instrumental.";
            }
        } catch (Exception e) {
            error = "Could not load lyrics. Check your internet connection.";
        } finally {
            if (connection != null) connection.disconnect();
        }
        final String lrc = synced, text = plain, failure = error;
        main.post(() -> { if (!closed) showLyrics(lrc, text, failure); });
    }

    private void showLyrics(String lrc, String plain, String error) {
        content.removeAllViews();
        TextView heading = message(getContext().getString(R.string.lyrics_heading), 28); heading.setTypeface(null, Typeface.BOLD);
        TextView title = message(song.title + " · " + song.artist, 14);
        title.setTextColor(androidx.core.content.ContextCompat.getColor(getContext(), R.color.colorTextLow));
        TextView credit = message("Lyrics by LRCLIB", 12);
        credit.setTextColor(androidx.core.content.ContextCompat.getColor(getContext(), R.color.colorTextLow));
        if (error != null) { message(error, 16); return; }
        if (lrc != null && !lrc.isEmpty()) {
            for (String raw : lrc.split("\\r?\\n")) {
                Matcher matcher = TIMESTAMP.matcher(raw);
                String text = TIMESTAMP.matcher(raw).replaceAll("").trim();
                while (matcher.find()) {
                    try {
                        int time = (int) ((Integer.parseInt(matcher.group(1)) * 60 + Double.parseDouble(matcher.group(2))) * 1000);
                        lines.add(new Line(time, text.isEmpty() ? "♪" : text));
                    } catch (NumberFormatException ignored) { }
                }
            }
            Collections.sort(lines, (a, b) -> Integer.compare(a.timeMs, b.timeMs));
        }
        if (lines.isEmpty()) {
            message(plain == null || plain.isEmpty() ? "No lyrics found for this track." : "Unsynced lyrics\n\n" + plain, 18);
            return;
        }
        message("Line synced · tap a line to seek", 13);
        for (Line line : lines) {
            line.view = message(line.text, 26);
            line.view.setTypeface(null, Typeface.BOLD);
            line.view.setAlpha(.45f);
            line.view.setOnClickListener(v -> player.seekTo(line.timeMs));
        }
        main.post(update);
    }

    private final Runnable update = new Runnable() {
        @Override public void run() {
            if (closed) return;
            Music current = player.getCurrentMusic();
            if (current == null || current.id != song.id) { dismiss(); return; }
            int position = player.getCurrentPosition();
            int index = -1;
            for (int i = 0; i < lines.size() && lines.get(i).timeMs <= position; i++) index = i;
            if (index != active) {
                if (active >= 0) { Motion.fadeTo(lines.get(active).view, .45f); lines.get(active).view.setTypeface(null, Typeface.BOLD); }
                active = index;
                if (active >= 0) {
                    View view = lines.get(active).view;
                    Motion.fadeTo(view, 1f); ((TextView) view).setTypeface(null, Typeface.BOLD);
                    int target = Math.max(0, view.getTop() - dp(100));
                    if (Motion.enabled(scroll)) scroll.smoothScrollTo(0, target);
                    else scroll.scrollTo(0, target);
                }
            }
            main.postDelayed(this, 250);
        }
    };
}
