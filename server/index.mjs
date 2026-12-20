import express from 'express';
import cors from 'cors';
import { Innertube, UniversalCache, Platform } from 'youtubei.js';
import { Readable } from 'node:stream';

// youtubei.js v18 requires a JS evaluator to decipher stream URLs.
Platform.shim.eval = async (data, env) => {
  const properties = [];
  if (env.n) {
    properties.push(`n: exportedVars.nFunction("${env.n}")`);
  }
  if (env.sig) {
    properties.push(`sig: exportedVars.sigFunction("${env.sig}")`);
  }
  const code = `${data.output}\nreturn { ${properties.join(', ')} }`;
  return new Function(code)();
};

const app = express();
const PORT = process.env.PORT || 3001;

app.use(cors());

let ytPromise = null;
async function getYT() {
  if (!ytPromise) {
    ytPromise = Innertube.create({
      cache: new UniversalCache(false),
      generate_session_locally: true,
    }).catch((err) => {
      ytPromise = null;
      throw err;
    });
  }
  return ytPromise;
}

function toText(value) {
  if (value == null) return '';
  if (typeof value === 'string') return value;
  if (typeof value === 'number') return String(value);
  if (typeof value === 'object') {
    if (typeof value.text === 'string') return value.text;
    if (typeof value.toString === 'function') {
      const s = value.toString();
      if (s && s !== '[object Object]') return s;
    }
  }
  return '';
}

function mapMusicItem(item) {
  if (!item) return null;
  // Prefer a real videoId for playback. Skip playlist-only items (no playable video).
  const videoId = item.id || item.endpoint?.payload?.videoId || item.video_id;
  const isPlayable =
    !!item.duration?.seconds ||
    item.item_type === 'song' ||
    item.item_type === 'video' ||
    item.item_type === 'music_video' ||
    !!item.endpoint?.payload?.videoId ||
    // MusicResponsiveListItem songs usually have a video id
    (typeof videoId === 'string' && videoId.length === 11);

  // If it looks like a playlist/mix card (no duration, not a song), skip it from song lists.
  if (!videoId) return null;
  if (!isPlayable && (item.item_type === 'playlist' || item.item_type === 'artist' || item.item_type === 'album')) {
    return null;
  }

  const thumbnails = item.thumbnails || item.thumbnail?.contents || item.thumbnail?.thumbnails || [];
  const thumbList = Array.isArray(thumbnails) ? thumbnails : Array.from(thumbnails);
  const thumb = thumbList.length
    ? (thumbList[Math.min(thumbList.length - 1, 2)]?.url || thumbList[thumbList.length - 1]?.url)
    : null;

  const artist =
    (item.artists && item.artists.map((a) => toText(a.name)).filter(Boolean).join(', ')) ||
    (item.authors && item.authors.map((a) => toText(a.name)).filter(Boolean).join(', ')) ||
    toText(item.author?.name) ||
    toText(item.subtitle) ||
    'Unknown Artist';

  const album = toText(item.album?.name) || '';
  const durationText = toText(item.duration?.text);
  const durationSeconds = Number(item.duration?.seconds) || 0;

  const title = toText(item.title) || toText(item.name) || 'Untitled';

  return {
    id: videoId,
    title,
    artist,
    album,
    duration: durationSeconds,
    durationText,
    cover: normalizeThumb(thumb, videoId),
  };
}

function normalizeThumb(url, videoId) {
  if (url && url.startsWith('//')) return `https:${url}`;
  if (url) return url;
  // fallback to YouTube thumbnail
  return `https://i.ytimg.com/vi/${videoId}/hqdefault.jpg`;
}

function extractShelfItems(shelf) {
  if (!shelf) return [];
  const contents = shelf.contents || shelf.items || [];
  return Array.from(contents).map(mapMusicItem).filter(Boolean);
}

app.get('/api/health', (_req, res) => {
  res.json({ ok: true });
});

app.get('/api/search', async (req, res) => {
  const q = String(req.query.q || '').trim();
  if (!q) return res.json({ results: [] });

  try {
    const yt = await getYT();
    const search = await yt.music.search(q, { type: 'song' });

    let items = [];
    // Prefer the songs shelf
    if (search.songs && search.songs.contents) {
      items = extractShelfItems(search.songs);
    } else if (search.contents) {
      // Fallback: collect from all shelves
      for (const section of Array.from(search.contents)) {
        if (section.contents) {
          items.push(...extractShelfItems(section));
        }
      }
    }

    // De-dup by id
    const seen = new Set();
    items = items.filter((t) => {
      if (!t || seen.has(t.id)) return false;
      seen.add(t.id);
      return true;
    }).slice(0, 24);

    res.json({ results: items });
  } catch (err) {
    console.error('Search error:', err);
    res.status(500).json({ error: 'Search failed', message: err?.message || String(err) });
  }
});

// Browse/home feed - return a mix of sections based on popular queries
app.get('/api/browse', async (_req, res) => {
  try {
    const yt = await getYT();
    // Use home feed from YT Music
    const home = await yt.music.getHomeFeed();

    const sections = [];
    const contents = Array.from(home.sections || home.contents || []);

    for (const section of contents) {
      const title = toText(section.header?.title) || toText(section.title) || 'Recommended';
      const rawItems = Array.from(section.contents || []);
      const items = rawItems.map(mapMusicItem).filter(Boolean).slice(0, 12);
      if (items.length > 0) {
        sections.push({ title, items });
      }
      if (sections.length >= 6) break;
    }

    // If home feed is sparse, fallback to a search
    if (sections.length === 0) {
      const fallback = await yt.music.search('top hits 2024', { type: 'song' });
      const items = extractShelfItems(fallback.songs).slice(0, 18);
      sections.push({ title: 'Top Hits', items });
    }

    res.json({ sections });
  } catch (err) {
    console.error('Browse error:', err);
    // Fallback: return search-based sections so the app still works
    try {
      const yt = await getYT();
      const queries = ['trending pop', 'chill vibes', 'top electronic'];
      const sections = [];
      for (const q of queries) {
        const r = await yt.music.search(q, { type: 'song' });
        const items = extractShelfItems(r.songs).slice(0, 10);
        if (items.length) sections.push({ title: q.replace(/\b\w/g, (m) => m.toUpperCase()), items });
      }
      return res.json({ sections });
    } catch (e2) {
      console.error('Browse fallback error:', e2);
      return res.status(500).json({ error: 'Browse failed', message: err?.message || String(err) });
    }
  }
});

// Stream audio. Proxies the audio so the browser <audio> can play it (avoids CORS).
app.get('/api/stream/:id', async (req, res) => {
  const videoId = String(req.params.id || '').trim();
  if (!videoId) return res.status(400).json({ error: 'Missing video id' });

  try {
    const yt = await getYT();

    // Get info to pick a format, then download/proxy
    const info = await yt.music.getInfo(videoId);

    // Choose an audio format
    const format = info.chooseFormat({ type: 'audio', quality: 'best' });
    if (!format) {
      return res.status(404).json({ error: 'No audio format available' });
    }

    const mimeType = format.mime_type || 'audio/webm';
    const contentLength = format.content_length;

    // Get the deciphered URL and fetch/proxy it
    let url = format.decipher(yt.session.player);
    if (url && typeof url.then === 'function') url = await url;

    const rangeHeader = req.headers.range;
    const headers = {
      'User-Agent': 'Mozilla/5.0',
      'Accept': '*/*',
    };
    if (rangeHeader) headers['Range'] = rangeHeader;

    const upstream = await fetch(url, { headers });

    // Forward status and relevant headers
    const status = upstream.status === 206 ? 206 : 200;
    res.status(status);
    res.setHeader('Content-Type', upstream.headers.get('content-type') || mimeType);
    const cl = upstream.headers.get('content-length') || contentLength;
    if (cl) res.setHeader('Content-Length', cl);
    const cr = upstream.headers.get('content-range');
    if (cr) res.setHeader('Content-Range', cr);
    const ar = upstream.headers.get('accept-ranges');
    res.setHeader('Accept-Ranges', ar || 'bytes');
    res.setHeader('Cache-Control', 'no-cache');

    if (!upstream.body) {
      return res.status(502).json({ error: 'No upstream body' });
    }

    // Convert web stream to node stream and pipe
    const nodeStream = Readable.fromWeb(upstream.body);
    nodeStream.on('error', (e) => {
      console.error('Stream pipe error:', e?.message || e);
      if (!res.headersSent) res.status(500).end();
      else res.end();
    });
    req.on('close', () => {
      nodeStream.destroy();
    });
    nodeStream.pipe(res);
  } catch (err) {
    console.error('Stream error for', videoId, err);
    if (!res.headersSent) {
      res.status(500).json({ error: 'Stream failed', message: err?.message || String(err) });
    }
  }
});

app.listen(PORT, () => {
  console.log(`Innertube API server listening on http://localhost:${PORT}`);
});
