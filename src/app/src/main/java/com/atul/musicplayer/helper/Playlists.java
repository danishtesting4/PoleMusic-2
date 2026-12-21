package com.atul.musicplayer.helper;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.text.InputType;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import com.atul.musicplayer.listener.MusicSelectListener;
import com.atul.musicplayer.model.Music;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Persistent mixed playlists: MediaStore IDs for local tracks, metadata for online tracks. */
public final class Playlists {
    private Playlists() { }
    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences("local_playlists", Context.MODE_PRIVATE); }
    private static JSONObject read(Context c) {
        try { return new JSONObject(prefs(c).getString("lists", "{}")); }
        catch (Exception e) { return new JSONObject(); }
    }
    private static void save(Context c, JSONObject data) { prefs(c).edit().putString("lists", data.toString()).apply(); }
    private static List<String> names(JSONObject data) {
        List<String> names = new ArrayList<>(); Iterator<String> keys = data.keys();
        while (keys.hasNext()) names.add(keys.next());
        java.util.Collections.sort(names, String.CASE_INSENSITIVE_ORDER); return names;
    }
    private static void create(Context c, Runnable after) {
        EditText input = new EditText(c); input.setSingleLine(true); input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        AlertDialog dialog = new AlertDialog.Builder(c).setTitle("New playlist").setView(input).setNegativeButton("Cancel", null).setPositiveButton("Create", null).create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name = input.getText().toString().trim(); JSONObject data = read(c);
            if (name.isEmpty() || data.has(name)) { input.setError(name.isEmpty() ? "Enter a name" : "Already exists"); return; }
            try { data.put(name, new JSONArray()); save(c, data); dialog.dismiss(); after.run(); }
            catch (Exception e) { Toast.makeText(c, "Could not create playlist", Toast.LENGTH_SHORT).show(); }
        }));
        dialog.show();
    }
    private static boolean matches(Object entry, Music song) {
        if (entry instanceof JSONObject) return song.isOnline() && song.absolutePath.equals(((JSONObject) entry).optString("url"));
        return !song.isOnline() && entry instanceof Number && ((Number) entry).longValue() == song.id;
    }
    private static JSONObject onlineEntry(Music song) throws Exception {
        JSONObject obj = new JSONObject(); obj.put("url", song.absolutePath); obj.put("title", song.title);
        obj.put("artist", song.artist); obj.put("art", song.albumArt); obj.put("duration", song.duration); return obj;
    }
    private static Music fromOnline(JSONObject obj) {
        String url = obj.optString("url", ""); if (!url.startsWith("https://")) return null;
        String title = obj.optString("title", "");
        return new Music(obj.optString("artist", ""), title, title, "YouTube Music", "@online", url,
                0, 0, 0, -1, -(1L + (url.hashCode() & 0xffffffffL)), obj.optLong("duration", 0), 0, Uri.parse(obj.optString("art", "")));
    }
    public static void addSong(Context c, Music song) {
        JSONObject data = read(c); List<String> names = names(data); List<String> choices = new ArrayList<>();
        choices.add("+ New playlist"); choices.addAll(names);
        new AlertDialog.Builder(c).setTitle("Add to playlist").setItems(choices.toArray(new String[0]), (d, which) -> {
            if (which == 0) { create(c, () -> addSong(c, song)); return; }
            try {
                String name = names.get(which - 1); JSONObject fresh = read(c); JSONArray ids = fresh.optJSONArray(name);
                if (ids == null) return;
                for (int i = 0; i < ids.length(); i++) if (matches(ids.opt(i), song)) { Toast.makeText(c, "Already in playlist", Toast.LENGTH_SHORT).show(); return; }
                if (song.isOnline()) ids.put(onlineEntry(song)); else ids.put(song.id);
                save(c, fresh); Toast.makeText(c, "Added to " + name, Toast.LENGTH_SHORT).show();
            } catch (Exception ignored) { Toast.makeText(c, "Could not add song", Toast.LENGTH_SHORT).show(); }
        }).show();
    }
    public static void browse(Context c, List<Music> library, MusicSelectListener listener) {
        List<String> names = names(read(c)); List<String> choices = new ArrayList<>(); choices.add("+ New playlist"); choices.addAll(names);
        new AlertDialog.Builder(c).setTitle("Playlists").setItems(choices.toArray(new String[0]), (d, which) -> {
            if (which == 0) create(c, () -> browse(c, library, listener));
            else open(c, names.get(which - 1), library, listener);
        }).setNegativeButton("Close", null).show();
    }
    private static void open(Context c, String name, List<Music> library, MusicSelectListener listener) {
        JSONArray ids = read(c).optJSONArray(name); List<Music> songs = new ArrayList<>();
        if (ids != null) for (int i = 0; i < ids.length(); i++) {
            Object entry = ids.opt(i);
            if (entry instanceof JSONObject) { Music song = fromOnline((JSONObject) entry); if (song != null) songs.add(song); }
            else for (Music song : library) if (matches(entry, song)) { songs.add(song); break; }
        }
        List<String> options = new ArrayList<>(); options.add("▶ Play all (" + songs.size() + ")"); options.add("Delete playlist");
        for (Music song : songs) options.add(song.title + " · " + song.artist);
        new AlertDialog.Builder(c).setTitle(name).setItems(options.toArray(new String[0]), (d, which) -> {
            if (which == 0) { if (!songs.isEmpty()) listener.playQueue(new ArrayList<>(songs), false); else Toast.makeText(c, "Playlist is empty", Toast.LENGTH_SHORT).show(); }
            else if (which == 1) new AlertDialog.Builder(c).setMessage("Delete " + name + "?").setNegativeButton("Cancel", null).setPositiveButton("Delete", (x,y) -> { JSONObject data = read(c); data.remove(name); save(c, data); }).show();
            else {
                Music song = songs.get(which - 2);
                new AlertDialog.Builder(c).setTitle(song.title).setItems(new String[]{"Play from here", "Remove from playlist"}, (x, action) -> {
                    if (action == 0) listener.playQueue(new ArrayList<>(songs.subList(which - 2, songs.size())), false);
                    else {
                        JSONObject data = read(c); JSONArray old = data.optJSONArray(name); JSONArray updated = new JSONArray();
                        if (old != null) for (int i = 0; i < old.length(); i++) if (!matches(old.opt(i), song)) updated.put(old.opt(i));
                        try { data.put(name, updated); save(c, data); open(c, name, library, listener); } catch (Exception ignored) { }
                    }
                }).show();
            }
        }).setNegativeButton("Back", (d,w) -> browse(c, library, listener)).show();
    }
}
