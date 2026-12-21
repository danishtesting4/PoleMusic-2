package com.atul.musicplayer;

import android.annotation.SuppressLint;
import android.app.Application;
import android.content.Context;
import org.schabi.newpipe.extractor.NewPipe;
import com.atul.musicplayer.online.ExtractorDownloader;

public class App extends Application {
    @SuppressLint("StaticFieldLeak")
    private static Context context;

    public static Context getContext() {
        return App.context;
    }

    public void onCreate() {
        super.onCreate();

        App.context = getApplicationContext();
        NewPipe.init(new ExtractorDownloader());
    }
}