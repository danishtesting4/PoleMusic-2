package com.atul.musicplayer.fragments;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.atul.musicplayer.MainActivity;
import com.atul.musicplayer.R;
import com.atul.musicplayer.adapter.SongsAdapter;
import com.atul.musicplayer.helper.ListHelper;
import com.atul.musicplayer.helper.Motion;
import com.atul.musicplayer.model.Music;
import com.atul.musicplayer.viewmodel.MainViewModel;
import java.util.ArrayList;
import java.util.List;

/** Search the device library or hand the same query to online discovery. */
public class DiscoverFragment extends Fragment {
    private final List<Music> library = new ArrayList<>();
    private final List<Music> results = new ArrayList<>();
    private SongsAdapter adapter;
    private EditText query;
    private TextView status;

    @Nullable @Override public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup parent, @Nullable Bundle state) {
        View view = inflater.inflate(R.layout.fragment_discover, parent, false);
        query = view.findViewById(R.id.discover_query);
        status = view.findViewById(R.id.discover_status);
        RecyclerView list = view.findViewById(R.id.discover_results);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new SongsAdapter((MainActivity) requireActivity(), results);
        list.setAdapter(adapter);
        query.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { filter(); }
            @Override public void afterTextChanged(Editable s) { }
        });
        query.setOnEditorActionListener((v, action, event) -> { if (action == EditorInfo.IME_ACTION_SEARCH) { filter(); return true; } return false; });
        view.findViewById(R.id.discover_online).setOnClickListener(v -> ((MainActivity) requireActivity()).openOnlineMusic(query.getText().toString().trim()));
        new ViewModelProvider(requireActivity()).get(MainViewModel.class).getSongsList().observe(getViewLifecycleOwner(), songs -> {
            library.clear(); if (songs != null) library.addAll(songs); filter();
        });
        Motion.reveal(view.findViewById(R.id.discover_online));
        return view;
    }
    private void filter() {
        if (query == null || adapter == null) return;
        String value = query.getText().toString().trim(); results.clear();
        if (!value.isEmpty()) results.addAll(ListHelper.searchMusicByName(library, value));
        adapter.notifyDataSetChanged();
        if (value.isEmpty()) status.setText(R.string.discover_initial);
        else status.setText(getResources().getQuantityString(R.plurals.discover_results_count, results.size(), results.size()));
    }
    @Override public void onDestroyView() { query = null; status = null; adapter = null; super.onDestroyView(); }
}
