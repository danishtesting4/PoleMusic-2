package com.atul.musicplayer;

import android.app.Activity;
import android.content.pm.PackageManager;
import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Handler;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.RelativeLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModelProvider;
import androidx.viewpager.widget.ViewPager;

import com.atul.musicplayer.activities.PlayerDialog;
import com.atul.musicplayer.activities.OnlineActivity;
import com.atul.musicplayer.activities.QueueDialog;
import com.atul.musicplayer.adapter.MainPagerAdapter;
import com.atul.musicplayer.dialogs.SleepTimerDialog;
import com.atul.musicplayer.dialogs.SleepTimerDisplayDialog;
import com.atul.musicplayer.helper.MusicLibraryHelper;
import com.atul.musicplayer.helper.Motion;
import com.atul.musicplayer.helper.PermissionHelper;
import com.atul.musicplayer.helper.ThemeHelper;
import com.atul.musicplayer.listener.MusicSelectListener;
import com.atul.musicplayer.listener.PlayerDialogListener;
import com.atul.musicplayer.listener.SleepTimerSetListener;
import com.atul.musicplayer.model.Music;
import com.atul.musicplayer.player.PlayerBuilder;
import com.atul.musicplayer.player.PlayerListener;
import com.atul.musicplayer.player.PlayerManager;
import com.atul.musicplayer.viewmodel.MainViewModel;
import com.bumptech.glide.Glide;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.tabs.TabLayout;

import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity
        implements MusicSelectListener, PlayerListener, View.OnClickListener, SleepTimerSetListener, PlayerDialogListener {

    public static boolean isSleepTimerRunning;
    public static MutableLiveData<Long> sleepTimerTick;
    private static CountDownTimer sleepTimer;
    private RelativeLayout playerView;
    private ImageView albumArt;
    private TextView songName;
    private TextView songDetails;
    private ImageButton play_pause;
    private LinearProgressIndicator progressIndicator;
    private PlayerDialog playerDialog;
    private QueueDialog queueDialog;
    private PlayerBuilder playerBuilder;
    private PlayerManager playerManager;
    private boolean albumState;
    private long displayedTrackId = Long.MIN_VALUE;
    private MainViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setTheme(ThemeHelper.getTheme(MPPreferences.getTheme(MainActivity.this)));
        AppCompatDelegate.setDefaultNightMode(MPPreferences.getThemeMode(MainActivity.this));
        setContentView(R.layout.activity_main);
        MPConstants.musicSelectListener = this;

        viewModel = new ViewModelProvider(this).get(MainViewModel.class);

        if (PermissionHelper.hasReadStoragePermission(MainActivity.this)) {
            fetchMusicList();
            setUpUiElements();
        } else {
            manageStoragePermission(MainActivity.this);
        }

        if (!PermissionHelper.hasNotificationPermission(MainActivity.this)) {
            PermissionHelper.requestNotificationPermission(MainActivity.this);
        }

        if (!PermissionHelper.hasForegroundPlaybackPermission(MainActivity.this)) {
            PermissionHelper.requestForegroundPlayback(MainActivity.this);
        }

        albumState = MPPreferences.getAlbumRequest(this);

        MaterialCardView playerLayout = findViewById(R.id.player_layout);
        albumArt = findViewById(R.id.albumArt);
        progressIndicator = findViewById(R.id.song_progress);
        playerView = findViewById(R.id.player_view);
        songName = findViewById(R.id.song_title);
        songDetails = findViewById(R.id.song_details);
        play_pause = findViewById(R.id.control_play_pause);
        ImageButton queue = findViewById(R.id.control_queue);

        play_pause.setOnClickListener(this);
        playerLayout.setOnClickListener(this);
        queue.setOnClickListener(this);
        findViewById(R.id.mini_next).setOnClickListener(this);
    }

    private void setPlayerView() {
        if (playerManager != null && playerManager.isPlaying()) {
            onMusicSet(playerManager.getCurrentMusic());
        }
    }

    private void fetchMusicList() {
        new Handler().post(() -> {
            List<Music> musicList = MusicLibraryHelper.fetchMusicLibrary(MainActivity.this);
            viewModel.setSongsList(musicList);
            viewModel.parseFolderList(musicList);
        });
    }

    public void setUpUiElements() {
        playerBuilder = new PlayerBuilder(MainActivity.this, this);
        MainPagerAdapter sectionsPagerAdapter = new MainPagerAdapter(
                getSupportFragmentManager(), this);

        ViewPager viewPager = findViewById(R.id.view_pager);
        viewPager.setAdapter(sectionsPagerAdapter);
        viewPager.setOffscreenPageLimit(3);

        TabLayout tabs = findViewById(R.id.tabs);
        int[] icons = {R.drawable.ic_controls_play, R.drawable.ic_search, R.drawable.ic_library_music};
        int[] labels = {R.string.tab_home, R.string.tab_search, R.string.tab_library};
        for (int i = 0; i < labels.length; i++) tabs.addTab(tabs.newTab().setIcon(icons[i]).setText(labels[i]));
        final boolean[] updating = {false};
        tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            private void navigate(TabLayout.Tab tab) {
                if (updating[0]) return;
                int[] destinations = {0, 4, 1};
                viewPager.setCurrentItem(destinations[tab.getPosition()], true);
            }
            @Override public void onTabSelected(TabLayout.Tab tab) { navigate(tab); }
            @Override public void onTabUnselected(TabLayout.Tab tab) { }
            @Override public void onTabReselected(TabLayout.Tab tab) { navigate(tab); }
        });
        viewPager.addOnPageChangeListener(new ViewPager.SimpleOnPageChangeListener() {
            @Override public void onPageSelected(int position) {
                int section = position == 0 ? 0 : position == 4 ? 1 : 2;
                TabLayout.Tab tab = tabs.getTabAt(section);
                if (tab != null && !tab.isSelected()) {
                    updating[0] = true; tab.select(); updating[0] = false;
                }
            }
        });
    }

    /** Library destinations: songs 1, artists 2, albums 3, settings 5. */
    public void openLibrarySection(int page) {
        if (page == 1 || page == 2 || page == 3 || page == 5) {
            ViewPager pager = findViewById(R.id.view_pager);
            pager.setCurrentItem(page, true);
        }
    }

    public void manageStoragePermission(Activity context) {
        // required a dialog?
        if (PermissionHelper.requirePermissionRationale(context)) {
            new MaterialAlertDialogBuilder(context)
                    .setTitle("Requesting permission")
                    .setMessage("Enable storage permission for accessing the media files.")
                    .setPositiveButton("Accept", (dialog, which) -> PermissionHelper.requestStoragePermission(context)).show();
        } else {
            PermissionHelper.requestStoragePermission(context);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            ThemeHelper.applySettings(this);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (playerBuilder != null)
            playerBuilder.unBindService();

        if (playerDialog != null)
            playerDialog.dismiss();

        if (queueDialog != null)
            queueDialog.dismiss();
    }

    @Override
    public void playQueue(List<Music> musicList, boolean shuffle) {
        if (shuffle) {
            Collections.shuffle(musicList);
        }

        if (!musicList.isEmpty()) {
            playerManager.setMusicList(musicList);
            setPlayerView();
        }
    }

    @Override
    public void addToQueue(List<Music> musicList) {
        if (!musicList.isEmpty()) {
            if (playerManager != null) playerManager.addMusicQueue(musicList);
            setPlayerView();
        }
    }

    @Override
    public void refreshMediaLibrary() {
        fetchMusicList();
    }

    @Override
    public void onPrepared() {
        playerManager = playerBuilder.getPlayerManager();
        setPlayerView();
    }

    @Override
    public void onStateChanged(int state) {
        if (state == State.PLAYING)
            play_pause.setImageResource(R.drawable.ic_controls_pause);
        else
            play_pause.setImageResource(R.drawable.ic_controls_play);
    }

    @Override
    public void onPositionChanged(int position) {
        progressIndicator.setProgress(position);
    }

    @Override
    public void onMusicSet(Music music) {
        songName.setText(music.title);
        songDetails.setText(
                String.format(Locale.getDefault(), "%s • %s",
                        music.artist, music.album));
        boolean newlyVisible = playerView.getVisibility() != View.VISIBLE;
        if (newlyVisible) Motion.reveal(playerView);
        else if (displayedTrackId != music.id) {
            Motion.pulse(albumArt);
            Motion.pulse(songName);
        }
        displayedTrackId = music.id;

        if (albumState)
            Glide.with(getApplicationContext())
                    .load(music.albumArt)
                    .placeholder(R.drawable.ic_album_art)
                    .error(R.drawable.ic_album_art)
                    .centerCrop()
                    .into(albumArt);

        if (playerManager != null && playerManager.isPlaying())
            play_pause.setImageResource(R.drawable.ic_controls_pause);
        else
            play_pause.setImageResource(R.drawable.ic_controls_play);
    }

    @Override
    public void onPlaybackCompleted() {
    }

    @Override
    public void onRelease() {
        playerView.animate().cancel();
        playerView.setVisibility(View.GONE);
        displayedTrackId = Long.MIN_VALUE;
    }

    @Override
    public void onClick(View v) {
        int id = v.getId();
        if (id == R.id.control_play_pause || id == R.id.control_queue || id == R.id.mini_next) Motion.pulse(v);

        if (id == R.id.control_play_pause)
            playerManager.playPause();

        else if (id == R.id.mini_next)
            playerManager.playNext();

        else if (id == R.id.control_queue)
            setUpQueueDialogHeadless();

        else if (id == R.id.player_layout)
            setUpPlayerDialog();
    }

    public void openOnlineMusic(String query) {
        Intent intent = new Intent(this, OnlineActivity.class);
        intent.putExtra("query", query);
        startActivityForResult(intent, 2401);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != 2401 || resultCode != RESULT_OK || data == null) return;
        java.util.ArrayList<Music> tracks = data.getParcelableArrayListExtra("tracks");
        if (tracks == null || tracks.isEmpty()) return;
        if (playerManager == null) {
            android.widget.Toast.makeText(this, "Player is still starting. Please try again.", android.widget.Toast.LENGTH_SHORT).show();
            return;
        }
        if (data.getBooleanExtra("enqueue", false)) addToQueue(tracks);
        else playQueue(tracks, false);
    }

    private void setUpPlayerDialog() {
        playerDialog = new PlayerDialog(this, playerManager, this);
        playerDialog.show();
    }

    @Override
    public void setTimer(int minutes) {
        if (!isSleepTimerRunning) {
            isSleepTimerRunning = true;
            sleepTimer = new CountDownTimer(minutes * 60 * 1000L, 1000) {
                @Override
                public void onTick(long l) {
                    if (sleepTimerTick == null) sleepTimerTick = new MutableLiveData<>();
                    sleepTimerTick.postValue(l);
                }

                @Override
                public void onFinish() {
                    isSleepTimerRunning = false;
                    playerManager.pauseMediaPlayer();
                }
            }.start();
        }
    }

    @Override
    public void cancelTimer() {
        if (isSleepTimerRunning && sleepTimer != null) {
            isSleepTimerRunning = false;
            sleepTimer.cancel();
        }
    }

    @Override
    public MutableLiveData<Long> getTick() {
        return sleepTimerTick;
    }


    @Override
    public void queueOptionSelect() {
        setUpQueueDialog();
    }

    @Override
    public void sleepTimerOptionSelect() {
        setUpSleepTimerDialog();
    }

    private void setUpQueueDialog() {
        queueDialog = new QueueDialog(MainActivity.this, playerManager.getPlayerQueue());
        queueDialog.setOnDismissListener(v -> {
            if (!this.isDestroyed()) {
                playerDialog.show();
            }
        });

        playerDialog.dismiss();
        queueDialog.show();
    }

    private void setUpQueueDialogHeadless() {
        queueDialog = new QueueDialog(MainActivity.this, playerManager.getPlayerQueue());
        queueDialog.show();
    }

    private void setUpSleepTimerDialog() {
        if (MainActivity.isSleepTimerRunning) {
            setUpSleepTimerDisplayDialog();
            return;
        }
        SleepTimerDialog sleepTimerDialog = new SleepTimerDialog(MainActivity.this, this);
        sleepTimerDialog.setOnDismissListener(v -> {
            if (!this.isDestroyed()) playerDialog.show();
        });

        playerDialog.dismiss();
        sleepTimerDialog.show();
    }

    private void setUpSleepTimerDisplayDialog() {
        SleepTimerDisplayDialog sleepTimerDisplayDialog = new SleepTimerDisplayDialog(MainActivity.this, this);
        sleepTimerDisplayDialog.setOnDismissListener(v -> {
            if (!this.isDestroyed()) playerDialog.show();
        });

        playerDialog.dismiss();
        sleepTimerDisplayDialog.show();
    }
}