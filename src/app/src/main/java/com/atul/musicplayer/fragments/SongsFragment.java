package com.atul.musicplayer.fragments;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.appcompat.widget.SearchView;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.atul.musicplayer.R;
import com.atul.musicplayer.MainActivity;
import com.atul.musicplayer.adapter.SongsAdapter;
import com.atul.musicplayer.helper.ListHelper;
import com.atul.musicplayer.helper.Playlists;
import com.atul.musicplayer.listener.MusicSelectListener;
import com.atul.musicplayer.model.Music;
import com.atul.musicplayer.viewmodel.MainViewModel;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

public class SongsFragment extends Fragment implements SearchView.OnQueryTextListener {

    private static MusicSelectListener listener;
    private final List<Music> musicList = new ArrayList<>();
    private MainViewModel viewModel;
    private SongsAdapter songsAdapter;
    private List<Music> unChangedList = new ArrayList<>();

    private MaterialToolbar toolbar;
    private SearchView searchView;
    private MaterialButton shuffleControl;
    private MaterialButton playAllControl;
    private TextView libraryCount;
    private TextView emptyState;

    public SongsFragment() {
        // Unused
    }

    public static SongsFragment newInstance(MusicSelectListener selectListener) {
        SongsFragment.listener = selectListener;
        return new SongsFragment();
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(MainViewModel.class);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_songs, container, false);

        toolbar = view.findViewById(R.id.search_toolbar);

        view.findViewById(R.id.library_artists).setOnClickListener(v -> ((MainActivity) requireActivity()).openLibrarySection(2));
        view.findViewById(R.id.library_albums).setOnClickListener(v -> ((MainActivity) requireActivity()).openLibrarySection(3));
        view.findViewById(R.id.library_settings).setOnClickListener(v -> ((MainActivity) requireActivity()).openLibrarySection(5));
        shuffleControl = view.findViewById(R.id.shuffle_button);
        emptyState = view.findViewById(R.id.songs_empty);
        libraryCount = view.findViewById(R.id.library_count);
        playAllControl = view.findViewById(R.id.play_all_button);
        playAllControl.setOnClickListener(v -> listener.playQueue(new ArrayList<>(musicList), false));
        view.findViewById(R.id.open_playlists).setOnClickListener(v -> Playlists.browse(requireContext(), unChangedList, listener));
        view.findViewById(R.id.open_online).setOnClickListener(v -> ((MainActivity) requireActivity()).openOnlineMusic(""));

        RecyclerView recyclerView = view.findViewById(R.id.songs_layout);
        recyclerView.setLayoutManager(new LinearLayoutManager(getActivity()));
        songsAdapter = new SongsAdapter(listener, musicList);
        recyclerView.setAdapter(songsAdapter);

        shuffleControl.setOnClickListener(v -> listener.playQueue(new ArrayList<>(musicList), true));
        viewModel.getSongsList().observe(getViewLifecycleOwner(), this::setUpUi);

        setUpOptions();
        return view;
    }

    private void setUpUi(List<Music> songList) {
        unChangedList = songList;
        updateAdapter(new ArrayList<>(unChangedList));
    }

    private void setUpOptions() {
        toolbar.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();

            if (id == R.id.search) {
                searchView = (SearchView) item.getActionView();
                setUpSearchView();
                return true;
            } else if (id == R.id.local_playlists) {
                Playlists.browse(requireContext(), unChangedList, listener);
                return true;
            } else if (id == R.id.online_music) {
                String query = searchView != null ? searchView.getQuery().toString().trim() : "";
                ((MainActivity) requireActivity()).openOnlineMusic(query);
                return true;
            } else if (id == R.id.search_youtube_music) {
                String query = searchView != null ? searchView.getQuery().toString().trim() : "";
                Uri url = Uri.parse("https://music.youtube.com/search").buildUpon().appendQueryParameter("q", query).build();
                startActivity(new Intent(Intent.ACTION_VIEW, url));
                return true;
            } else if (id == R.id.menu_sort_asc) {
                updateAdapter(ListHelper.sortMusic(musicList, false));
                return true;
            } else if (id == R.id.menu_sort_dec) {
                updateAdapter(ListHelper.sortMusic(musicList, true));
                return true;
            } else if (id == R.id.menu_newest_first) {
                updateAdapter(ListHelper.sortMusicByDateAdded(musicList, false));
                return true;
            } else if (id == R.id.menu_oldest_first) {
                updateAdapter(ListHelper.sortMusicByDateAdded(musicList, true));
                return true;
            }

            return false;
        });
        toolbar.setNavigationOnClickListener(v -> {
            if (searchView == null || searchView.isIconified())
                requireActivity().finish();
        });
    }

    private void setUpSearchView() {
        searchView.setOnQueryTextListener(this);
    }

    @Override
    public boolean onQueryTextSubmit(String query) {
        onQueryTextChange(query);
        return true;
    }

    @Override
    public boolean onQueryTextChange(String query) {
        setSearchResult(query);
        return true;
    }

    private void setSearchResult(String query) {
        if (!query.isEmpty()) {
            updateAdapter(ListHelper.searchMusicByName(unChangedList, query));
        } else {
            updateAdapter(unChangedList);
        }
    }

    @SuppressLint("NotifyDataSetChanged")
    private void updateAdapter(List<Music> list) {
        musicList.clear();
        musicList.addAll(list);
        songsAdapter.notifyDataSetChanged();

        libraryCount.setText(getResources().getQuantityString(R.plurals.library_song_count, musicList.size(), musicList.size()));
        shuffleControl.setEnabled(!musicList.isEmpty());
        playAllControl.setEnabled(!musicList.isEmpty());
        emptyState.setText(searchView != null && searchView.getQuery().length() > 0 ? R.string.no_search_results : R.string.no_songs);
        emptyState.setVisibility(musicList.isEmpty() ? View.VISIBLE : View.GONE);
    }
}