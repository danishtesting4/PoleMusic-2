import { formatTime } from "../api/musicApi";

const CATEGORY_CHIPS = [
  { name: "Pop", color: "#ff6b8a", image: "https://images.unsplash.com/photo-1493225457124-a3eb161ffa5f?auto=format&fit=crop&w=800&h=500&q=80" },
  { name: "Hip-Hop", color: "#f59e6c", image: "https://images.unsplash.com/photo-1511379938547-c1f69419868d?auto=format&fit=crop&w=800&h=500&q=80" },
  { name: "Electronic", color: "#7c5cff", image: "https://images.unsplash.com/photo-1470225620780-dba8ba36b745?auto=format&fit=crop&w=800&h=500&q=80" },
  { name: "Chill", color: "#4ecdc4", image: "https://images.unsplash.com/photo-1459749411175-04bf5292ceea?auto=format&fit=crop&w=800&h=500&q=80" },
  { name: "Focus", color: "#6bb3f8", image: "https://images.unsplash.com/photo-1506157786151-b8491531f063?auto=format&fit=crop&w=800&h=500&q=80" },
  { name: "Rock", color: "#a3c76e", image: "https://images.unsplash.com/photo-1460723237483-7a6dc9d0b212?auto=format&fit=crop&w=800&h=500&q=80" },
];

function IconPlay({ size = 20 }) {
  return (
    <svg width={size} height={size} viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
      <path d="M8 5.5v13l11-6.5L8 5.5z" />
    </svg>
  );
}
function IconPause({ size = 20 }) {
  return (
    <svg width={size} height={size} viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
      <path d="M7 5.5h3v13H7v-13zm7 0h3v13h-3v-13z" />
    </svg>
  );
}
function IconSearch({ size = 20 }) {
  return (
    <svg width={size} height={size} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" aria-hidden="true">
      <circle cx="11" cy="11" r="7" />
      <path d="M20 20l-3.5-3.5" />
    </svg>
  );
}

export default function SearchView({
  query,
  setQuery,
  results,
  loading,
  error,
  currentTrackId,
  isPlaying,
  onPlayTrack,
  onPickCategory,
}) {
  const hasQuery = query.trim().length > 0;

  return (
    <div className="page search-page">
      <header className="page-header">
        <p className="page-eyebrow">Library</p>
        <h1 className="page-title">Search</h1>
      </header>

      <div className="search-page-bar">
        <span className="search-page-bar-icon"><IconSearch /></span>
        <input
          className="search-page-input"
          type="text"
          placeholder="Artists, songs, or albums"
          value={query}
          onChange={(e) => setQuery(e.target.value)}
          aria-label="Search music"
          autoFocus
        />
        {query && (
          <button className="search-clear" onClick={() => setQuery("")} aria-label="Clear search">
            Clear
          </button>
        )}
      </div>

      {error && (
        <div className="notice-banner error-banner" role="status">
          <span>{error}</span>
        </div>
      )}

      {!hasQuery && (
        <section className="section">
          <div className="section-header">
            <div>
              <h2 className="section-title">Browse Categories</h2>
              <p className="section-subtitle">Tap a category to search real music</p>
            </div>
          </div>
          <div className="category-grid">
            {CATEGORY_CHIPS.map((cat) => (
              <button
                key={cat.name}
                className="category-card category-card-btn"
                style={{ "--cat-color": cat.color }}
                onClick={() => onPickCategory(cat.name)}
              >
                <img src={cat.image} alt="" className="category-image" loading="lazy" />
                <div className="category-overlay" />
                <span className="category-name">{cat.name}</span>
              </button>
            ))}
          </div>
        </section>
      )}

      {hasQuery && (
        <section className="section">
          <div className="section-header">
            <div>
              <h2 className="section-title">Results</h2>
              <p className="section-subtitle">
                {loading
                  ? `Searching for "${query}"…`
                  : results.length === 0
                    ? `No results for "${query}"`
                    : `${results.length} ${results.length === 1 ? "song" : "songs"} found`}
              </p>
            </div>
          </div>

          {loading && results.length === 0 && (
            <div className="loading-state">
              <div className="loading-spinner" aria-hidden="true" />
              <p>Searching YouTube Music…</p>
            </div>
          )}

          {results.length > 0 && (
            <div className="song-list">
              <div className="song-list-header">
                <span className="col-index">#</span>
                <span className="col-title">Title</span>
                <span className="col-album">Album</span>
                <span className="col-duration">Time</span>
              </div>
              {results.map((track, index) => {
                const active = currentTrackId === track.id;
                return (
                  <button
                    key={track.id}
                    className={`song-row ${active ? "active" : ""}`}
                    onClick={() => onPlayTrack(track.id)}
                  >
                    <span className="col-index">
                      <span className="song-index">{index + 1}</span>
                      <span className="song-row-play">
                        {active && isPlaying ? <IconPause size={16} /> : <IconPlay size={16} />}
                      </span>
                    </span>
                    <span className="col-title song-title-cell">
                      <img src={track.cover} alt="" className="song-row-art" />
                      <span className="song-row-meta">
                        <span className={`song-row-title ${active ? "accent" : ""}`}>{track.title}</span>
                        <span className="song-row-artist">{track.artist}</span>
                      </span>
                    </span>
                    <span className="col-album song-row-album">{track.album || "—"}</span>
                    <span className="col-duration song-row-duration">{formatTime(track.duration)}</span>
                  </button>
                );
              })}
            </div>
          )}

          {!loading && hasQuery && results.length === 0 && !error && (
            <div className="empty-state inline-empty">
              <div className="empty-icon">
                <IconSearch size={28} />
              </div>
              <h3>Nothing found</h3>
              <p>Try a different song, artist, or album name.</p>
            </div>
          )}
        </section>
      )}
    </div>
  );
}
