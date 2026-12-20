import { useEffect, useMemo, useRef, useState } from "react";
import "./App.css";
import { searchMusic, getBrowse, normalizeTrack } from "./api/musicApi";
import BrowseView from "./components/BrowseView";
import SearchView from "./components/SearchView";
import PlaylistView from "./components/PlaylistView";
import NowPlayingBar from "./components/NowPlayingBar";

const VIEWS = {
  BROWSE: "browse",
  SEARCH: "search",
  PLAYLIST: "playlist",
};

function IconSearch({ size = 18 }) {
  return (
    <svg width={size} height={size} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" aria-hidden="true">
      <circle cx="11" cy="11" r="7" />
      <path d="M20 20l-3.5-3.5" />
    </svg>
  );
}
function IconMusic() {
  return (
    <svg width="18" height="18" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
      <path d="M9 3v12.26A2.5 2.5 0 1 0 10.5 17.5V8h8v7.26a2.5 2.5 0 1 0 1.5 2.24V3H9z" />
    </svg>
  );
}
function IconBrowse() {
  return (
    <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" aria-hidden="true">
      <rect x="3" y="3" width="8" height="8" rx="2" />
      <rect x="13" y="3" width="8" height="8" rx="2" />
      <rect x="3" y="13" width="8" height="8" rx="2" />
      <rect x="13" y="13" width="8" height="8" rx="2" />
    </svg>
  );
}
function IconNote() {
  return (
    <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" aria-hidden="true">
      <path d="M9 18V5l12-2v13" />
      <circle cx="7" cy="18" r="2" />
      <circle cx="19" cy="16" r="2" />
    </svg>
  );
}
function LogoMark() {
  return (
    <div className="logo-mark" aria-hidden="true">
      <span className="logo-mark-inner"><IconMusic /></span>
    </div>
  );
}

function buildPlaylistFromSection(section) {
  return {
    id: section.id,
    name: section.title,
    description: `Real tracks from YouTube Music — ${section.title}.`,
    cover: section.items[0]?.cover || "",
    trackIds: section.items.map((t) => t.id),
    tracks: section.items,
  };
}

export default function App() {
  const audioRef = useRef(null);
  const [view, setView] = useState({ name: VIEWS.BROWSE });
  const [query, setQuery] = useState("");
  const [browseSections, setBrowseSections] = useState([]);
  const [browseLoading, setBrowseLoading] = useState(true);
  const [browseError, setBrowseError] = useState("");

  const [searchResults, setSearchResults] = useState([]);
  const [searchLoading, setSearchLoading] = useState(false);
  const [searchError, setSearchError] = useState("");

  // Track catalog: id -> track (merged from browse + search + played)
  const [catalog, setCatalog] = useState({});

  const [queue, setQueue] = useState([]);
  const [queueIndex, setQueueIndex] = useState(0);
  const [isPlaying, setIsPlaying] = useState(false);
  const [currentTime, setCurrentTime] = useState(0);
  const [duration, setDuration] = useState(0);
  const [volume, setVolume] = useState(0.85);
  const [shuffle, setShuffle] = useState(false);
  const [repeat, setRepeat] = useState("off"); // off | all | one
  const [shuffleOrder, setShuffleOrder] = useState([]);
  const [playError, setPlayError] = useState("");

  const currentTrackId = queue[queueIndex] || null;
  const currentTrack = currentTrackId ? catalog[currentTrackId] || null : null;

  const playlists = useMemo(() => browseSections.map(buildPlaylistFromSection), [browseSections]);
  const activePlaylistId = view.name === VIEWS.PLAYLIST ? view.playlistId : null;
  const activePlaylist = playlists.find((p) => p.id === activePlaylistId) || null;

  function mergeTracks(tracks) {
    if (!tracks || tracks.length === 0) return;
    setCatalog((prev) => {
      let changed = false;
      const next = { ...prev };
      for (const t of tracks) {
        if (!t || !t.id) continue;
        if (!next[t.id]) {
          next[t.id] = t;
          changed = true;
        }
      }
      return changed ? next : prev;
    });
  }

  // Load browse on mount
  useEffect(() => {
    const ac = new AbortController();
    setBrowseLoading(true);
    setBrowseError("");
    getBrowse(ac.signal)
      .then((sections) => {
        setBrowseSections(sections);
        const all = sections.flatMap((s) => s.items);
        mergeTracks(all);
        // Seed queue with first section
        if (all.length > 0) {
          setQueue((q) => (q.length === 0 ? all.map((t) => t.id) : q));
        }
      })
      .catch((err) => {
        if (err.name === "AbortError") return;
        setBrowseError(err.message || "Failed to load browse content.");
      })
      .finally(() => {
        if (!ac.signal.aborted) setBrowseLoading(false);
      });
    return () => ac.abort();
  }, []);

  // Search (debounced)
  useEffect(() => {
    const q = query.trim();
    if (!q) {
      setSearchResults([]);
      setSearchError("");
      setSearchLoading(false);
      return;
    }
    const ac = new AbortController();
    setSearchLoading(true);
    setSearchError("");
    const timer = setTimeout(() => {
      searchMusic(q, ac.signal)
        .then((results) => {
          setSearchResults(results);
          mergeTracks(results);
        })
        .catch((err) => {
          if (err.name === "AbortError") return;
          setSearchError(err.message || "Search failed.");
          setSearchResults([]);
        })
        .finally(() => {
          if (!ac.signal.aborted) setSearchLoading(false);
        });
    }, 350);
    return () => {
      clearTimeout(timer);
      ac.abort();
    };
  }, [query]);

  // Keep audio volume in sync
  useEffect(() => {
    const audio = audioRef.current;
    if (audio) audio.volume = volume;
  }, [volume]);

  // Load track when currentTrack changes
  useEffect(() => {
    const audio = audioRef.current;
    if (!audio) return;
    if (!currentTrack) {
      audio.pause();
      audio.removeAttribute("src");
      audio.load();
      return;
    }
    const wasCurrent = audio.dataset.trackId === currentTrack.id;
    if (!wasCurrent) {
      setPlayError("");
      audio.dataset.trackId = currentTrack.id;
      audio.src = currentTrack.audio;
      audio.load();
      setCurrentTime(0);
      setDuration(currentTrack.duration || 0);
      if (isPlaying) {
        const p = audio.play();
        if (p && typeof p.catch === "function") {
          p.catch((err) => {
            console.error("Play error:", err);
            setPlayError("Couldn't play this track. Try another one.");
            setIsPlaying(false);
          });
        }
      }
    }
  }, [currentTrack, isPlaying]);

  // Play/pause toggle for same track
  useEffect(() => {
    const audio = audioRef.current;
    if (!audio || !currentTrack) return;
    const isSame = audio.dataset.trackId === currentTrack.id;
    if (!isSame) return;
    if (isPlaying) {
      const p = audio.play();
      if (p && typeof p.catch === "function") {
        p.catch((err) => {
          console.error("Play error:", err);
          setPlayError("Couldn't play this track. Try another one.");
          setIsPlaying(false);
        });
      }
    } else {
      audio.pause();
    }
  }, [isPlaying, currentTrack]);

  function handleTimeUpdate() {
    const audio = audioRef.current;
    if (!audio) return;
    setCurrentTime(audio.currentTime || 0);
    if (Number.isFinite(audio.duration) && audio.duration > 0) setDuration(audio.duration);
  }

  function handleLoadedMetadata() {
    const audio = audioRef.current;
    if (!audio) return;
    if (Number.isFinite(audio.duration) && audio.duration > 0) setDuration(audio.duration);
  }

  function makeShuffleOrder(trackIds) {
    const ids = [...trackIds];
    for (let i = ids.length - 1; i > 0; i--) {
      const j = Math.floor(Math.random() * (i + 1));
      [ids[i], ids[j]] = [ids[j], ids[i]];
    }
    return ids;
  }

  function playTrackList(trackIds, startTrackId) {
    if (!trackIds || trackIds.length === 0) return;
    const startIndex = Math.max(0, trackIds.indexOf(startTrackId));
    setQueue(trackIds);
    setQueueIndex(startIndex);
    setCurrentTime(0);
    setIsPlaying(true);
    setPlayError("");
    setShuffleOrder(makeShuffleOrder(trackIds));
  }

  function playTrack(trackId, contextTrackIds) {
    const list = contextTrackIds && contextTrackIds.length ? contextTrackIds : queue;
    if (currentTrackId === trackId) {
      setIsPlaying((p) => !p);
      return;
    }
    playTrackList(list.length ? list : [trackId], trackId);
  }

  function playPlaylist(playlist, startTrackId) {
    const ids = (playlist.tracks || []).map((t) => t.id);
    if (ids.length === 0) return;
    mergeTracks(playlist.tracks);
    playTrackList(ids, startTrackId || ids[0]);
  }

  function getNextIndex(direction) {
    if (queue.length === 0) return 0;
    if (shuffle) {
      const currentId = queue[queueIndex];
      const order = shuffleOrder.length === queue.length ? shuffleOrder : queue;
      const pos = order.indexOf(currentId);
      const nextPos = (pos + direction + order.length) % order.length;
      const nextId = order[nextPos];
      const idx = queue.indexOf(nextId);
      return idx >= 0 ? idx : 0;
    }
    return (queueIndex + direction + queue.length) % queue.length;
  }

  function handleNext() {
    if (queue.length === 0) return;
    if (repeat === "one") {
      const audio = audioRef.current;
      if (audio) { audio.currentTime = 0; audio.play().catch(() => {}); }
      setCurrentTime(0);
      return;
    }
    if (!shuffle && repeat === "off" && queueIndex === queue.length - 1) {
      setIsPlaying(false);
      setCurrentTime(0);
      const audio = audioRef.current;
      if (audio) { audio.pause(); audio.currentTime = 0; }
      return;
    }
    setQueueIndex(getNextIndex(1));
    setIsPlaying(true);
  }

  function handlePrev() {
    const audio = audioRef.current;
    if (audio && audio.currentTime > 3) {
      audio.currentTime = 0;
      setCurrentTime(0);
      return;
    }
    if (queue.length === 0) return;
    setQueueIndex(getNextIndex(-1));
    setIsPlaying(true);
  }

  function handleSeek(e) {
    const value = Number(e.target.value);
    const audio = audioRef.current;
    if (!audio || !Number.isFinite(value)) return;
    audio.currentTime = value;
    setCurrentTime(value);
  }

  function handleVolume(e) {
    const v = Number(e.target.value);
    setVolume(v);
    const audio = audioRef.current;
    if (audio) audio.volume = v;
  }

  function toggleShuffle() {
    setShuffle((s) => {
      const next = !s;
      if (next) setShuffleOrder(makeShuffleOrder(queue));
      return next;
    });
  }

  function cycleRepeat() {
    setRepeat((r) => (r === "off" ? "all" : r === "all" ? "one" : "off"));
  }

  function openBrowse() { setView({ name: VIEWS.BROWSE }); }
  function openSearch() { setView({ name: VIEWS.SEARCH }); }
  function openPlaylist(playlistId) { setView({ name: VIEWS.PLAYLIST, playlistId }); }

  function handleSearchChange(e) {
    setQuery(e.target.value);
    if (view.name !== VIEWS.SEARCH) setView({ name: VIEWS.SEARCH });
  }

  function handlePickCategory(name) {
    setQuery(name);
    setView({ name: VIEWS.SEARCH });
  }

  const featuredSection = browseSections[0] || null;
  const featuredTrack = featuredSection?.items?.[0] || null;

  return (
    <div className="app">
      <audio
        ref={audioRef}
        onTimeUpdate={handleTimeUpdate}
        onLoadedMetadata={handleLoadedMetadata}
        onEnded={handleNext}
        onError={() => {
          // ignore empty src errors
          if (!audioRef.current?.src || audioRef.current.src === window.location.href) return;
          setPlayError("Couldn't play this track. It may be unavailable.");
          setIsPlaying(false);
        }}
        preload="metadata"
      />

      <div className="app-body">
        <aside className="sidebar">
          <div className="sidebar-top">
            <div className="brand" onClick={openBrowse} role="button" tabIndex={0} onKeyDown={(e) => e.key === "Enter" && openBrowse()}>
              <LogoMark />
              <span className="brand-name">Music</span>
            </div>

            <div className="search-box">
              <span className="search-box-icon"><IconSearch /></span>
              <input
                className="search-input"
                type="text"
                placeholder="Search"
                value={query}
                onChange={handleSearchChange}
                onFocus={() => { if (view.name !== VIEWS.SEARCH) setView({ name: VIEWS.SEARCH }); }}
                aria-label="Search music"
              />
            </div>
          </div>

          <nav className="sidebar-nav" aria-label="Main">
            <p className="nav-section-label">Library</p>
            <button className={`nav-item ${view.name === VIEWS.BROWSE ? "active" : ""}`} onClick={openBrowse}>
              <span className="nav-icon"><IconBrowse /></span>
              <span className="nav-label">Browse</span>
            </button>
            <button className={`nav-item ${view.name === VIEWS.SEARCH ? "active" : ""}`} onClick={openSearch}>
              <span className="nav-icon"><IconNote /></span>
              <span className="nav-label">Search</span>
            </button>
          </nav>

          <div className="sidebar-playlists">
            <p className="nav-section-label">Playlists</p>
            <ul className="playlist-list">
              {playlists.length === 0 && !browseLoading && (
                <li className="sidebar-empty">Playlists will appear after browse loads.</li>
              )}
              {playlists.map((pl) => (
                <li key={pl.id}>
                  <button
                    className={`nav-item playlist-nav-item ${activePlaylistId === pl.id ? "active" : ""}`}
                    onClick={() => openPlaylist(pl.id)}
                  >
                    <span className="nav-icon playlist-nav-icon">
                      {pl.cover ? <img src={pl.cover} alt="" className="playlist-nav-thumb" /> : <span className="playlist-nav-thumb placeholder" />}
                    </span>
                    <span className="nav-label">{pl.name}</span>
                  </button>
                </li>
              ))}
            </ul>
          </div>

          <div className="sidebar-footer">
            <div className="sidebar-now-hint">
              <span className="sidebar-now-dot" style={{ opacity: isPlaying ? 1 : 0.3 }} />
              <span className="sidebar-now-text">{isPlaying ? "Playing now" : "Ready to play"}</span>
            </div>
          </div>
        </aside>

        <main className="main">
          <div className="main-inner">
            {playError && (
              <div className="notice-banner error-banner" role="status">
                <span>{playError}</span>
                <button className="notice-dismiss" onClick={() => setPlayError("")}>Dismiss</button>
              </div>
            )}

            {view.name === VIEWS.BROWSE && (
              <BrowseView
                sections={browseSections}
                loading={browseLoading}
                error={browseError}
                currentTrackId={currentTrackId}
                isPlaying={isPlaying}
                onPlayTrack={(trackId, list) => { mergeTracks(list); playTrack(trackId, list.map((t) => t.id)); }}
                onOpenPlaylist={openPlaylist}
                onPlayPlaylist={playPlaylist}
                onPickCategory={handlePickCategory}
                onRetry={() => {
                  setBrowseLoading(true);
                  setBrowseError("");
                  getBrowse()
                    .then((sections) => { setBrowseSections(sections); mergeTracks(sections.flatMap((s) => s.items)); })
                    .catch((err) => setBrowseError(err.message || "Failed to load browse content."))
                    .finally(() => setBrowseLoading(false));
                }}
              />
            )}

            {view.name === VIEWS.SEARCH && (
              <SearchView
                query={query}
                setQuery={setQuery}
                results={searchResults}
                loading={searchLoading}
                error={searchError}
                currentTrackId={currentTrackId}
                isPlaying={isPlaying}
                onPlayTrack={(trackId) => playTrack(trackId, searchResults.map((t) => t.id))}
                onPickCategory={handlePickCategory}
              />
            )}

            {view.name === VIEWS.PLAYLIST && activePlaylist && (
              <PlaylistView
                playlist={activePlaylist}
                tracks={activePlaylist.tracks}
                currentTrackId={currentTrackId}
                isPlaying={isPlaying}
                onPlayTrack={(trackId) => playTrack(trackId, activePlaylist.tracks.map((t) => t.id))}
                onPlayAll={() => playPlaylist(activePlaylist)}
                onShufflePlay={() => {
                  const ids = activePlaylist.tracks.map((t) => t.id);
                  if (ids.length === 0) return;
                  const shuffled = makeShuffleOrder(ids);
                  setQueue(shuffled);
                  setQueueIndex(0);
                  setShuffle(true);
                  setShuffleOrder(shuffled);
                  setIsPlaying(true);
                  mergeTracks(activePlaylist.tracks);
                }}
              />
            )}

            {view.name === VIEWS.PLAYLIST && !activePlaylist && (
              <div className="empty-state">
                <h2>Playlist not found</h2>
                <p>Pick a playlist from the sidebar.</p>
              </div>
            )}
          </div>
        </main>
      </div>

      <NowPlayingBar
        track={currentTrack}
        isPlaying={isPlaying}
        currentTime={currentTime}
        duration={duration || (currentTrack ? currentTrack.duration : 0)}
        volume={volume}
        shuffle={shuffle}
        repeat={repeat}
        onTogglePlay={() => {
          if (!currentTrack) {
            const first = browseSections[0]?.items?.[0];
            if (first) {
              mergeTracks(browseSections.flatMap((s) => s.items));
              playTrackList(browseSections.flatMap((s) => s.items).map((t) => t.id), first.id);
            }
            return;
          }
          setIsPlaying((p) => !p);
        }}
        onPrev={handlePrev}
        onNext={handleNext}
        onSeek={handleSeek}
        onVolume={handleVolume}
        onToggleShuffle={toggleShuffle}
        onCycleRepeat={cycleRepeat}
      />
    </div>
  );
}
