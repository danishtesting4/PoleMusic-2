package com.atul.musicplayer.fragments;

import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.atul.musicplayer.MainActivity;
import com.atul.musicplayer.R;
import com.atul.musicplayer.helper.Motion;
import com.atul.musicplayer.helper.SavedOnline;
import com.atul.musicplayer.model.Music;
import com.atul.musicplayer.viewmodel.MainViewModel;
import com.bumptech.glide.Glide;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Discovery shortcuts and saved online tracks. Mood cards launch searches, not curated feeds. */
public class ListenNowFragment extends Fragment {
    private LinearLayout saved;
    private TextView hint;
    private View play;
    private LinearLayout quick;
    private View quickScroll, discover;
    private TextView quickHint;
    private LinearLayout speed;
    private View speedSection;
    private final List<Music> localTracks = new ArrayList<>();

    private int dp(int n) { return (int) (n * getResources().getDisplayMetrics().density + .5f); }

    @Nullable @Override public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup parent, @Nullable Bundle state) {
        View root = inflater.inflate(R.layout.fragment_listen_now, parent, false);
        root.findViewById(R.id.home_settings).setOnClickListener(v -> ((MainActivity) requireActivity()).openLibrarySection(5));
        quick = root.findViewById(R.id.home_quick); quickScroll = root.findViewById(R.id.home_quick_scroll);
        quickHint = root.findViewById(R.id.home_quick_hint); discover = root.findViewById(R.id.home_discover);
        speed = root.findViewById(R.id.home_speed); speedSection = root.findViewById(R.id.home_speed_section);
        root.findViewById(R.id.home_discover).setOnClickListener(v -> ((MainActivity) requireActivity()).openOnlineMusic(""));
        LinearLayout moods = root.findViewById(R.id.home_moods);
        String[] names = {"Chill", "Focus", "Pop", "Indie", "Workout"};
        int[][] colors = {
                {0xff51507c, 0xff272745}, {0xff386b72, 0xff203c53}, {0xffac3453, 0xff5f1f47},
                {0xff9b543f, 0xff502b3e}, {0xff914349, 0xff492441}
        };
        for (int i = 0; i < names.length; i++) addMood(moods, names[i], colors[i]);
        saved = root.findViewById(R.id.home_saved);
        hint = root.findViewById(R.id.home_saved_hint);
        play = root.findViewById(R.id.home_saved_play);
        play.setOnClickListener(v -> {
            List<Music> tracks = SavedOnline.get(requireContext());
            if (!tracks.isEmpty()) ((MainActivity) requireActivity()).playQueue(tracks, false);
        });
        new ViewModelProvider(requireActivity()).get(MainViewModel.class).getSongsList().observe(getViewLifecycleOwner(), songs -> {
            localTracks.clear(); if (songs != null) localTracks.addAll(songs);
            refreshSaved();
        });
        Motion.reveal(root.findViewById(R.id.home_discover));
        return root;
    }

    private void addMood(LinearLayout parent, String mood, int[] colors) {
        MaterialCardView card = new MaterialCardView(requireContext());
        card.setRadius(dp(12)); card.setCardElevation(0); card.setStrokeWidth(0);
        card.setClickable(true); card.setFocusable(true);
        card.setContentDescription(getString(R.string.home_mood_accessibility, mood));
        card.setOnClickListener(v -> ((MainActivity) requireActivity()).openOnlineMusic(mood + " music"));
        LinearLayout content = new LinearLayout(requireContext());
        content.setOrientation(LinearLayout.VERTICAL); content.setGravity(Gravity.BOTTOM); content.setPadding(dp(14), dp(12), dp(14), dp(13));
        GradientDrawable background = new GradientDrawable(GradientDrawable.Orientation.TL_BR, colors);
        content.setBackground(background);
        TextView eyebrow = new TextView(requireContext());
        eyebrow.setText("EXPLORE  ↗"); eyebrow.setTextColor(0xffe9e3ea); eyebrow.setTextSize(10); eyebrow.setLetterSpacing(.08f);
        TextView title = new TextView(requireContext());
        title.setText(mood); title.setTextColor(Color.WHITE); title.setTextSize(20); title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        content.addView(eyebrow); content.addView(title);
        card.addView(content, new ViewGroup.LayoutParams(-1, -1));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(145), dp(104));
        params.setMarginEnd(dp(10)); parent.addView(card, params);
    }

    @Override public void onResume() { super.onResume(); refreshSaved(); }

    private void showTrackOptions(Music song) {
        new AlertDialog.Builder(requireContext()).setTitle(song.title)
                .setItems(new String[]{"Add to queue", "Remove from saved"}, (dialog, which) -> {
                    if (which == 0) ((MainActivity) requireActivity()).addToQueue(Collections.singletonList(song));
                    else { SavedOnline.toggle(requireContext(), song); refreshSaved(); }
                }).show();
    }

    private void refreshSaved() {
        if (saved == null || !isAdded()) return;
        saved.removeAllViews();
        List<Music> tracks = SavedOnline.get(requireContext());
        List<Music> picks = new ArrayList<>(tracks);
        picks.addAll(localTracks);
        renderQuickPicks(picks);
        renderSpeedDial();
        hint.setText(tracks.isEmpty() ? getString(R.string.home_saved_empty)
                : getResources().getQuantityString(R.plurals.home_saved_count, tracks.size(), tracks.size()));
        play.setVisibility(tracks.isEmpty() ? View.GONE : View.VISIBLE);
        for (int i = 0; i < Math.min(tracks.size(), 5); i++) {
            final int position = i;
            Music song = tracks.get(i);
            LinearLayout row = new LinearLayout(requireContext());
            row.setGravity(Gravity.CENTER_VERTICAL); row.setPadding(0, dp(6), 0, dp(6));
            row.setBackgroundResource(android.R.drawable.list_selector_background); row.setClickable(true); row.setFocusable(true);
            MaterialCardView cover = new MaterialCardView(requireContext()); cover.setRadius(dp(8)); cover.setCardElevation(0); cover.setStrokeWidth(0);
            ImageView art = new ImageView(requireContext()); art.setScaleType(ImageView.ScaleType.CENTER_CROP); art.setContentDescription(null);
            cover.addView(art, new ViewGroup.LayoutParams(-1, -1)); row.addView(cover, new LinearLayout.LayoutParams(dp(56), dp(56)));
            Glide.with(this).load(song.albumArt).placeholder(R.drawable.ic_album_art).error(R.drawable.ic_album_art).into(art);
            LinearLayout labels = new LinearLayout(requireContext()); labels.setPadding(dp(12), 0, 0, 0); labels.setOrientation(LinearLayout.VERTICAL);
            TextView title = new TextView(requireContext()); title.setText(song.title); title.setTextColor(ContextCompat.getColor(requireContext(), R.color.colorTextHigh));
            title.setTextSize(16); title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL)); title.setSingleLine(true); title.setEllipsize(TextUtils.TruncateAt.END);
            TextView artist = new TextView(requireContext()); artist.setText(song.artist); artist.setTextColor(ContextCompat.getColor(requireContext(), R.color.colorTextLow));
            artist.setTextSize(13); artist.setSingleLine(true); artist.setEllipsize(TextUtils.TruncateAt.END);
            labels.addView(title); labels.addView(artist); row.addView(labels, new LinearLayout.LayoutParams(0, -2, 1));
            ImageButton more = new ImageButton(requireContext()); more.setImageResource(R.drawable.ic_more);
            more.setBackgroundResource(android.R.color.transparent); more.setColorFilter(ContextCompat.getColor(requireContext(), R.color.colorTextLow));
            more.setContentDescription(getString(R.string.home_saved_more, song.title)); more.setPadding(dp(13), dp(13), dp(13), dp(13));
            more.setOnClickListener(v -> showTrackOptions(song)); row.addView(more, new LinearLayout.LayoutParams(dp(48), dp(48)));
            row.setOnClickListener(v -> ((MainActivity) requireActivity()).playQueue(new ArrayList<>(tracks.subList(position, tracks.size())), false));
            row.setOnLongClickListener(v -> { showTrackOptions(song); return true; });
            saved.addView(row);
        }
        if (tracks.size() > 5) hint.append(" · Showing 5; Play saved songs plays all");
    }

    private void renderQuickPicks(List<Music> tracks) {
        quick.removeAllViews();
        quickScroll.setVisibility(tracks.isEmpty() ? View.GONE : View.VISIBLE);
        discover.setVisibility(tracks.isEmpty() ? View.VISIBLE : View.GONE);
        quickHint.setText(tracks.isEmpty() ? "Add music to your device or save an online song to see it here." : getString(R.string.quick_picks_hint));
        for (int i = 0; i < Math.min(tracks.size(), 10); i++) {
            int index = i; Music song = tracks.get(i);
            MaterialCardView card = new MaterialCardView(requireContext());
            card.setRadius(dp(22)); card.setCardElevation(0); card.setStrokeWidth(0); card.setClickable(true); card.setFocusable(true);
            card.setContentDescription("Play " + song.title);
            FrameLayout frame = new FrameLayout(requireContext());
            ImageView image = new ImageView(requireContext()); image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            frame.addView(image, new FrameLayout.LayoutParams(-1, -1));
            Glide.with(this).load(song.albumArt).placeholder(R.drawable.ic_album_art).error(R.drawable.ic_album_art).into(image);
            View shade = new View(requireContext());
            shade.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0x11000000, 0xee000000}));
            frame.addView(shade, new FrameLayout.LayoutParams(-1, -1));
            LinearLayout label = new LinearLayout(requireContext()); label.setOrientation(LinearLayout.VERTICAL); label.setPadding(dp(18), 0, dp(70), dp(19));
            TextView title = new TextView(requireContext()); title.setText(song.title); title.setTextColor(Color.WHITE); title.setTextSize(18); title.setTypeface(Typeface.DEFAULT, Typeface.BOLD); title.setMaxLines(2); title.setEllipsize(TextUtils.TruncateAt.END);
            TextView artist = new TextView(requireContext()); artist.setText(song.artist); artist.setTextColor(0xffeeeeee); artist.setTextSize(13); artist.setSingleLine(true);
            label.addView(title); label.addView(artist);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM); frame.addView(label, lp);
            ImageView playMark = new ImageView(requireContext());
            playMark.setImageResource(R.drawable.ic_controls_play); playMark.setColorFilter(Color.WHITE); playMark.setPadding(dp(14), dp(14), dp(14), dp(14));
            GradientDrawable circle = new GradientDrawable(); circle.setShape(GradientDrawable.OVAL); circle.setColor(0xffd04d61); playMark.setBackground(circle);
            FrameLayout.LayoutParams playParams = new FrameLayout.LayoutParams(dp(48), dp(48), Gravity.BOTTOM | Gravity.END); playParams.setMargins(0, 0, dp(14), dp(16)); frame.addView(playMark, playParams);
            card.addView(frame, new ViewGroup.LayoutParams(-1, -1));
            card.setOnClickListener(v -> ((MainActivity) requireActivity()).playQueue(new ArrayList<>(tracks.subList(index, tracks.size())), false));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(Math.min(dp(300), Math.max(dp(220), getResources().getDisplayMetrics().widthPixels - dp(72))), dp(280)); params.setMarginEnd(dp(10)); quick.addView(card, params);
        }
    }

    private void renderSpeedDial() {
        if (speed == null) return;
        speed.removeAllViews(); speedSection.setVisibility(localTracks.isEmpty() ? View.GONE : View.VISIBLE);
        List<Music> queue = new ArrayList<>(localTracks);
        for (int i = 0; i < Math.min(queue.size(), 12); i++) {
            int index = i; Music song = queue.get(i);
            LinearLayout item = new LinearLayout(requireContext()); item.setOrientation(LinearLayout.VERTICAL); item.setClickable(true); item.setFocusable(true);
            item.setContentDescription("Play " + song.title);
            MaterialCardView card = new MaterialCardView(requireContext()); card.setRadius(dp(16)); card.setCardElevation(0); card.setStrokeWidth(0);
            ImageView image = new ImageView(requireContext()); image.setScaleType(ImageView.ScaleType.CENTER_CROP); image.setContentDescription(null);
            card.addView(image, new ViewGroup.LayoutParams(-1, -1)); item.addView(card, new LinearLayout.LayoutParams(dp(118), dp(118)));
            Glide.with(this).load(song.albumArt).placeholder(R.drawable.ic_album_art).error(R.drawable.ic_album_art).into(image);
            TextView title = new TextView(requireContext()); title.setText(song.title); title.setTextColor(ContextCompat.getColor(requireContext(), R.color.colorTextHigh));
            title.setTextSize(14); title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL)); title.setSingleLine(true); title.setEllipsize(TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(-1, -2); textParams.topMargin = dp(8); item.addView(title, textParams);
            TextView artist = new TextView(requireContext()); artist.setText(song.artist); artist.setTextSize(12); artist.setTextColor(ContextCompat.getColor(requireContext(), R.color.colorTextLow)); artist.setSingleLine(true); artist.setEllipsize(TextUtils.TruncateAt.END); item.addView(artist);
            item.setOnClickListener(v -> ((MainActivity) requireActivity()).playQueue(new ArrayList<>(queue.subList(index, queue.size())), false));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(118), -2); params.setMarginEnd(dp(12)); speed.addView(item, params);
        }
    }

    @Override public void onDestroyView() { saved = null; hint = null; play = null; quick = null; quickScroll = null; discover = null; quickHint = null; speed = null; speedSection = null; super.onDestroyView(); }
}
