import { formatTime } from "../api/musicApi";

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
function IconShuffle({ size = 18 }) {
  return (
    <svg width={size} height={size} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" aria-hidden="true">
      <path d="M16 3h5v5M4 20 21 3M21 16v5h-5M15 15l6 6M4 4l5 5" />
    </svg>
  );
}

export default function PlaylistView({
  playlist,
  tracks,
  currentTrackId,
  isPlaying,
  onPlayTrack,
  onPlayAll,
  onShufflePlay,
}) {
  const totalSeconds = tracks.reduce((sum, t) => sum + (t.duration || 0), 0);
  const totalMinutes = Math.round(totalSeconds / 60);

  return (
    <div className="page playlist-page">
      <header className="playlist-hero">
        <div className="playlist-hero-art-wrap">
          <img src={playlist.cover} alt="" className="playlist-hero-art" />
        </div>
        <div className="playlist-hero-meta">
          <p className="page-eyebrow">Playlist</p>
          <h1 className="playlist-hero-title">{playlist.name}</h1>
          <p className="playlist-hero-desc">{playlist.description}</p>
          <p className="playlist-hero-stats">
            {tracks.length} {tracks.length === 1 ? "song" : "songs"}{totalMinutes > 0 ? ` · ${totalMinutes} min` : ""}
          </p>
          <div className="playlist-hero-actions">
            <button className="btn-primary" onClick={onPlayAll}>
              <span className="btn-icon"><IconPlay size={18} /></span>
              Play
            </button>
            <button className="btn-secondary" onClick={onShufflePlay}>
              <span className="btn-icon"><IconShuffle size={16} /></span>
              Shuffle
            </button>
          </div>
        </div>
      </header>

      <section className="section">
        <div className="song-list">
          <div className="song-list-header">
            <span className="col-index">#</span>
            <span className="col-title">Title</span>
            <span className="col-album">Album</span>
            <span className="col-duration">Time</span>
          </div>
          {tracks.map((track, index) => {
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
      </section>
    </div>
  );
}
