// SPDX-License-Identifier: GPL-3.0-or-later
package com.atul.musicplayer.online;

import org.schabi.newpipe.extractor.downloader.Downloader;
import org.schabi.newpipe.extractor.downloader.Request;
import org.schabi.newpipe.extractor.downloader.Response;
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import javax.annotation.Nonnull;
import okhttp3.OkHttpClient;
import okhttp3.RequestBody;

/** HTTP transport for NewPipe Extractor. */
public final class ExtractorDownloader extends Downloader {
    private final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS).build();

    @Override public Response execute(@Nonnull Request request) throws IOException, ReCaptchaException {
        byte[] bytes = request.dataToSend();
        RequestBody body = bytes == null ? null : RequestBody.create(null, bytes);
        okhttp3.Request.Builder builder = new okhttp3.Request.Builder()
                .url(request.url()).method(request.httpMethod(), body)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/130.0 Mobile Safari/537.36");
        for (Map.Entry<String, List<String>> entry : request.headers().entrySet()) {
            builder.removeHeader(entry.getKey());
            for (String value : entry.getValue()) builder.addHeader(entry.getKey(), value);
        }
        try (okhttp3.Response result = client.newCall(builder.build()).execute()) {
            if (result.code() == 429) throw new ReCaptchaException("Rate limit or verification required", request.url());
            String text = result.body() == null ? null : result.body().string();
            return new Response(result.code(), result.message(), result.headers().toMultimap(), text, result.request().url().toString());
        }
    }
}
