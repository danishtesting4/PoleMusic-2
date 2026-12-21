// SPDX-License-Identifier: GPL-3.0-or-later
package com.atul.musicplayer.online;

import android.net.Uri;

import com.atul.musicplayer.model.Music;
import org.schabi.newpipe.extractor.InfoItem;
import org.schabi.newpipe.extractor.MediaFormat;
import org.schabi.newpipe.extractor.ServiceList;
import org.schabi.newpipe.extractor.channel.ChannelInfoItem;
import org.schabi.newpipe.extractor.search.SearchExtractor;
import org.schabi.newpipe.extractor.search.SearchInfo;
import org.schabi.newpipe.extractor.services.youtube.linkHandler.YoutubeSearchQueryHandlerFactory;
import org.schabi.newpipe.extractor.stream.AudioStream;
import org.schabi.newpipe.extractor.stream.DeliveryMethod;
import org.schabi.newpipe.extractor.stream.StreamInfo;
import org.schabi.newpipe.extractor.stream.StreamInfoItem;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Search metadata and resolve fresh audio URLs only when a track is played. */
public final class OnlineMusic {
    private OnlineMusic() { }
    public static List<InfoItem> search(String query, boolean artists) throws Exception {
        String filter = artists ? YoutubeSearchQueryHandlerFactory.CHANNELS : YoutubeSearchQueryHandlerFactory.MUSIC_SONGS;
        SearchExtractor extractor = ServiceList.YouTube.getSearchExtractor(query, Collections.singletonList(filter), "");
        extractor.fetchPage();
        List<InfoItem> filtered = new ArrayList<>();
        for (InfoItem item : SearchInfo.getInfo(extractor).getRelatedItems()) {
            if ((artists && item instanceof ChannelInfoItem) || (!artists && item instanceof StreamInfoItem)) filtered.add(item);
        }
        return filtered;
    }
    public static Music toMusic(StreamInfoItem item) {
        String image = item.getThumbnails().isEmpty() ? "" : item.getThumbnails().get(0).getUrl();
        long id = -(1L + (item.getUrl().hashCode() & 0xffffffffL));
        return new Music(item.getUploaderName(), item.getName(), item.getName(), "YouTube Music", "@online", item.getUrl(),
                0, 0, 0, -1, id, Math.max(0, item.getDuration()) * 1000, 0, Uri.parse(image));
    }
    public static String resolveAudio(String url) throws Exception {
        StreamInfo info = StreamInfo.getInfo(ServiceList.YouTube, url);
        AudioStream best = null;
        for (AudioStream stream : info.getAudioStreams()) {
            if (!stream.isUrl() || stream.getDeliveryMethod() != DeliveryMethod.PROGRESSIVE_HTTP || stream.getFormat() != MediaFormat.M4A) continue;
            if (!stream.getContent().startsWith("https://")) continue;
            if (best == null || stream.getAverageBitrate() > best.getAverageBitrate()) best = stream;
        }
        if (best == null) throw new IllegalStateException("No compatible audio stream is available.");
        return best.getContent();
    }
}
