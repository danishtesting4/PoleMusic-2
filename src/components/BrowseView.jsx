import { formatTime } from "../api/musicApi";

const CATEGORY_CHIPS = [
  { name: "Pop", color: "#ff6b8a", image: "https://images.unsplash.com/photo-1493225457124-a3eb161ffa5f?auto=format&fit=crop&w=800&h=500&q=80" },
  { name: "Hip-Hop", color: "#f59e6c", image: "https://images.unsplash.com/photo-1511379938547-c1f69419868d?auto=format&fit=crop&w=800&h=500&q=80" },
  { name: "Electronic", color: "#7c5cff", image: "https://images.unsplash.com/photo-1470225620780-dba8ba36b745?auto=format&fit=crop&w=800&h=500&q=80" },
  { name: "Chill", color: "#4ecdc4", image: "https://images.unsplash.com/photo-1459749411175-04bf5292ceea?auto=format&fit=crop&w=800&h=500&q=80" },
  { name: "Focus", color: "#6bb3f8", image: "https://images.unsplash.com/photo-1506157786151-b8491531f063?auto=format&fit=crop&w=800&h=500&q=80" },
  { name: "Rock", color: "#a3c76e", image: "https://images.unsplash.com/photo-1460723237483-7a6dc9d0b212?auto=format&fit=crop&w=800&h=500&q=80" },
];

function IconPlay({ size = 24 }) {
  return (
    <svg width={size} height={size} viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
      <path d="M8 5.5v13l11-6.5L8 5.5z" />
    </svg>
  );
}
function IconPause({ size = 24 }) {
  return (
    <svg width={size} height={size} viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
      <path d="M7 5.5h3v13H7v-13zm7 0h3v13h-3v-13z" />
    </svg>
  );
}

export default function BrowseView({
  sections,
  loading,
  error,
  currentTrackId,
  isPlaying,
  onPlayTrack,
  onOpenPlaylist,
  onPlayPlaylist,
  onPickCategory,
  onRetry,
}) {
  const featuredSection = sections[0] || null;
  const featured = featuredSection?.items?.[0] || null;
  const featuredList = featuredSection?.items || [];

  return (
    <div className="page browse-page">
      <header className="page-header">
        <p className="page-eyebrow">Home</p>
        <h1 className="page-title">Browse</h1>
      </header>

      {error && (
        <div className="notice-banner error-banner" role="status">
          <span>{error}</span>
          <button className="notice-dismiss" onClick={onRetry}>Retry</button>
        </div>
      )}

      {loading && sections.length === 0 && (
        <div className="loading-state">
          <div className="loading-spinner" aria-hidden="true" />
          <p>Loading music from YouTube Music…</p>
        </div>
      )}

      {!loading && !error && sections.length === 0 && (
        <div className="empty-state inline-empty">
          <h3>No music loaded</h3>
          <p>We couldn&apos;t load browse content. Make sure the Innertube server is running and try again.</p>
          <button className="btn-primary" style={{ marginTop: 16 }} onClick={onRetry}>
            <span className="btn-icon"><IconPlay size={18} /></span>
            Retry
          </button>
        </div>
      )}

      {featured && (
        <section className="hero-card" aria-label="Featured">
          <div className="hero-media">
            <img src={featured.cover} alt="" className="hero-image" />
            <div className="hero-overlay" />
          </div>
          <div className="hero-content">
            <p className="hero-tag">Featured</p>
            <h2 className="hero-title">{featured.title}</h2>
            <p className="hero-subtitle">
              {featured.artist}{featured.album ? ` · ${featured.album}` : ""}
            </p>
            <div className="hero-actions">
              <button className="btn-primary" onClick={() => onPlayTrack(featured.id, featuredList)}>
                <span className="btn-icon"><IconPlay size={18} /></span>
                Play
              </button>
              <button
                className="btn-secondary"
                onClick={() => {
                  if (featuredList.length > 0) onPlayTrack(featuredList[0].id, featuredList);
                }}
              >
                Play section
              </button>
            </div>
          </div>
        </section>
      )}

      {sections.slice(0, 2).map((section) => (
        <TrackSection
          key={section.id}
          section={section}
          currentTrackId={currentTrackId}
          isPlaying={isPlaying}
          onPlayTrack={onPlayTrack}
        />
      ))}

      {sections.length > 0 && (
        <section className="section">
          <div className="section-header">
            <div>
              <h2 className="section-title">Playlists</h2>
              <p className="section-subtitle">Real mixes pulled from YouTube Music</p>
            </div>
          </div>
          <div className="playlist-grid">
            {sections.slice(0, 4).map((section) => {
              const pl = {
                id: section.id,
                name: section.title,
                description: `A mix of ${section.items.length} tracks.`,
                cover: section.items[0]?.cover || "",
                tracks: section.items,
                trackIds: section.items.map((t) => t.id),
              };
              return (
                <div key={section.id} className="playlist-card">
                  <div
                    className="playlist-card-art-wrap"
                    onClick={() => onOpenPlaylist(section.id)}
                    role="button"
                    tabIndex={0}
                    onKeyDown={(e) => { if (e.key === "Enter" || e.key === " ") { e.preventDefault(); onOpenPlaylist(section.id); } }}
                  >
                    <img src={pl.cover} alt="" className="playlist-card-art" loading="lazy" />
                    <div className="playlist-card-overlay">
                      <button
                        className="playlist-card-play"
                        aria-label={`Play ${pl.name}`}
                        onClick={(e) => { e.stopPropagation(); onPlayPlaylist(pl); }}
                      >
                        <IconPlay size={26} />
                      </button>
                    </div>
                  </div>
                  <button className="playlist-card-meta" onClick={() => onOpenPlaylist(section.id)}>
                    <p className="playlist-card-name">{pl.name}</p>
                    <p className="playlist-card-desc">{pl.description}</p>
                  </button>
                </div>
              );
            })}
          </div>
        </section>
      )}

      {sections.slice(2).map((section) => (
        <TrackSection
          key={section.id}
          section={section}
          currentTrackId={currentTrackId}
          isPlaying={isPlaying}
          onPlayTrack={onPlayTrack}
        />
      ))}

      <section className="section">
        <div className="section-header">
          <div>
            <h2 className="section-title">Browse Categories</h2>
            <p className="section-subtitle">Find music by mood and genre</p>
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
    </div>
  );
}

function TrackSection({ section, currentTrackId, isPlaying, onPlayTrack }) {
  const items = section.items.slice(0, 6);
  return (
    <section className="section">
      <div className="section-header">
        <div>
          <h2 className="section-title">{section.title}</h2>
          <p className="section-subtitle">From YouTube Music</p>
        </div>
      </div>
      <div className="track-grid">
        {items.map((track) => {
          const active = currentTrackId === track.id;
          return (
            <button
              key={track.id}
              className={`track-card ${active ? "active" : ""}`}
              onClick={() => onPlayTrack(track.id, section.items)}
            >
              <div className="track-card-art-wrap">
                <img src={track.cover} alt="" className="track-card-art" loading="lazy" />
                <div className="track-card-overlay">
                  <span className="track-card-play">
                    {active && isPlaying ? <IconPause size={28} /> : <IconPlay size={28} />}
                  </span>
                </div>
                {active && isPlaying && (
                  <span className="playing-badge" aria-label="Playing">
                    <span className="bar" /><span className="bar" /><span className="bar" />
                  </span>
                )}
              </div>
              <div className="track-card-meta">
                <p className={`track-card-title ${active ? "accent" : ""}`}>{track.title}</p>
                <p className="track-card-artist">{track.artist}</p>
              </div>
            </button>
          );
        })}
      </div>
    </section>
  );
}
