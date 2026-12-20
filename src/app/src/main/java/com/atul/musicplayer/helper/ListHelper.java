package com.atul.musicplayer.helper;

import com.atul.musicplayer.MPConstants;
import com.atul.musicplayer.model.Album;
import com.atul.musicplayer.model.Artist;
import com.atul.musicplayer.model.Music;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.text.Normalizer;

public class ListHelper {

    // Match all query words across the available fields, ignoring accents and case.
    private static String searchKey(String value) {
        return Normalizer.normalize(ifNull(value), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT);
    }

    private static boolean matches(String query, String... fields) {
        String q = searchKey(query).trim();
        if (q.isEmpty()) return true;
        StringBuilder text = new StringBuilder();
        for (String field : fields) text.append(searchKey(field)).append(' ');
        for (String term : q.split("\\s+")) {
            if (text.indexOf(term) < 0) return false;
        }
        return true;
    }

    public static List<Music> searchMusicByName(List<Music> list, String query) {
        List<Music> filterList = new ArrayList<>();
        for (Music m : list) {
            if (matches(query, m.title, m.displayName, m.artist, m.album)) filterList.add(m);
        }
        return filterList;
    }

    public static List<Music> sortMusicByDateAdded(List<Music> list, boolean reverse) {
        List<Music> newList = new ArrayList<>(list);
        Collections.sort(newList, new SongComparator(MPConstants.SORT_MUSIC_BY_DATE_ADDED));

        if (reverse)
            Collections.reverse(newList);

        return newList;
    }

    public static List<Music> sortMusic(List<Music> list, boolean reverse) {
        List<Music> newList = new ArrayList<>(list);
        Collections.sort(newList, new SongComparator(MPConstants.SORT_MUSIC_BY_TITLE));

        if (reverse)
            Collections.reverse(newList);

        return newList;
    }

    public static List<Artist> searchArtistByName(List<Artist> artistList, String query) {
        List<Artist> filterList = new ArrayList<>();
        for (Artist a : artistList) {
            if (matches(query, a.name)) {
                filterList.add(a);
            }
        }
        return filterList;
    }

    public static List<Artist> sortArtistByName(List<Artist> artistList, boolean reverse) {
        List<Artist> list = new ArrayList<>(artistList);
        Collections.sort(list, new ArtistComparator(MPConstants.SORT_ARTIST_BY_NAME));

        if (reverse)
            Collections.reverse(list);

        return list;
    }

    public static List<Artist> sortArtistBySongs(List<Artist> artistList, boolean reverse) {
        List<Artist> list = new ArrayList<>(artistList);
        Collections.sort(list, new ArtistComparator(MPConstants.SORT_ARTIST_BY_SONGS));

        if (reverse)
            Collections.reverse(list);

        return list;
    }

    public static List<Artist> sortArtistByAlbums(List<Artist> artistList, boolean reverse) {
        List<Artist> list = new ArrayList<>(artistList);
        Collections.sort(list, new ArtistComparator(MPConstants.SORT_ARTIST_BY_ALBUMS));

        if (reverse)
            Collections.reverse(list);

        return list;
    }

    public static List<Album> searchByAlbumName(List<Album> albumList, String query) {
        List<Album> filterList = new ArrayList<>();
        for (Album a : albumList) {
            if (matches(query, a.title, a.artist)) {
                filterList.add(a);
            }
        }
        return filterList;
    }

    public static List<Album> sortAlbumByName(List<Album> albumList, boolean reverse) {
        List<Album> list = new ArrayList<>(albumList);
        Collections.sort(list, new AlbumComparator(MPConstants.SORT_ALBUM_BY_TITLE));

        if (reverse)
            Collections.reverse(list);

        return list;
    }

    public static List<Album> sortAlbumBySongs(List<Album> albumList, boolean reverse) {
        List<Album> list = new ArrayList<>(albumList);
        Collections.sort(list, new AlbumComparator(MPConstants.SORT_ALBUM_BY_SONGS));

        if (reverse)
            Collections.reverse(list);

        return list;
    }

    public static List<Album> sortAlbumByDuration(List<Album> albumList, boolean reverse) {
        List<Album> list = new ArrayList<>(albumList);
        Collections.sort(list, new AlbumComparator(MPConstants.SORT_ALBUM_BY_DURATION));

        if (reverse)
            Collections.reverse(list);

        return list;
    }

    public static String ifNull(String val) {
        return val == null ? "" : val;
    }

    public static class SongComparator implements Comparator<Music> {
        private final int mode;

        public SongComparator(int mode) {
            this.mode = mode;
        }

        @Override
        public int compare(Music m1, Music m2) {
            if (mode == MPConstants.SORT_MUSIC_BY_TITLE)
                return m1.title.compareTo(m2.title);

            else if (mode == MPConstants.SORT_MUSIC_BY_DATE_ADDED)
                return Long.compare(m2.dateAdded, m1.dateAdded);

            return 0;
        }
    }

    static class ArtistComparator implements Comparator<Artist> {
        private final int mode;

        public ArtistComparator(int mode) {
            this.mode = mode;
        }

        @Override
        public int compare(Artist a1, Artist a2) {
            if (mode == MPConstants.SORT_ARTIST_BY_NAME)
                return a1.name.compareTo(a2.name);

            else if (mode == MPConstants.SORT_ARTIST_BY_SONGS)
                return Integer.compare(a2.songCount, a1.songCount);

            else if (mode == MPConstants.SORT_ARTIST_BY_ALBUMS)
                return Integer.compare(a2.albumCount, a1.albumCount);

            return 0;
        }
    }

    public static class AlbumComparator implements Comparator<Album> {
        private final int mode;

        public AlbumComparator(int mode) {
            this.mode = mode;
        }

        @Override
        public int compare(Album a1, Album a2) {
            if (mode == MPConstants.SORT_ALBUM_BY_TITLE)
                return a1.title.compareTo(a2.title);

            else if (mode == MPConstants.SORT_ALBUM_BY_SONGS)
                return Integer.compare(a2.music.size(), a1.music.size());

            else if (mode == MPConstants.SORT_ALBUM_BY_DURATION)
                return Long.compare(a2.duration, a1.duration);

            return 0;
        }
    }
}


