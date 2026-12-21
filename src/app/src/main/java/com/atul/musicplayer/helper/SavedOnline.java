package com.atul.musicplayer.helper;

import android.content.Context;
import android.net.Uri;
import com.atul.musicplayer.model.Music;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

/** Metadata bookmarks only. Audio remains online and is fetched when played. */
public final class SavedOnline {
    private static final String PREFS = "online_saved_tracks";
    private SavedOnline() { }
    public static List<Music> get(Context context) {
        List<Music> tracks = new ArrayList<>();
        try {
            JSONArray data = new JSONArray(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("tracks", "[]"));
            for (int i = 0; i < data.length(); i++) {
                JSONObject obj = data.optJSONObject(i);
                if (obj == null) continue;
                String url = obj.optString("url", "");
                if (!url.startsWith("https://")) continue;
                String title = obj.optString("title", ""), artist = obj.optString("artist", "");
                tracks.add(new Music(artist, title, title, "YouTube Music", "@online", url,
                        0, 0, 0, -1, -(1L + (url.hashCode() & 0xffffffffL)), obj.optLong("duration", 0), 0,
                        Uri.parse(obj.optString("art", ""))));
            }
        } catch (Exception ignored) { }
        return tracks;
    }
    public static boolean contains(Context context, String url) {
        for (Music song : get(context)) if (song.absolutePath.equals(url)) return true;
        return false;
    }
    public static void toggle(Context context, Music song) {
        if (!song.isOnline()) return;
        List<Music> tracks = get(context);
        boolean existed = false;
        for (int i = tracks.size() - 1; i >= 0; i--) if (tracks.get(i).absolutePath.equals(song.absolutePath)) { tracks.remove(i); existed = true; }
        if (!existed) tracks.add(0, song);
        JSONArray data = new JSONArray();
        for (Music track : tracks) try {
            JSONObject obj = new JSONObject(); obj.put("url", track.absolutePath); obj.put("title", track.title);
            obj.put("artist", track.artist); obj.put("art", track.albumArt); obj.put("duration", track.duration); data.put(obj);
        } catch (Exception ignored) { }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("tracks", data.toString()).apply();
    }
}
