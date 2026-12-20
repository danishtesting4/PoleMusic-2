import { formatTime } from "../api/musicApi";

function IconPlay() {
  return (
    <svg width="28" height="28" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
      <path d="M8 5.5v13l11-6.5L8 5.5z" />
    </svg>
  );
}
function IconPause() {
  return (
    <svg width="28" height="28" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
      <path d="M7 5.5h3v13H7v-13zm7 0h3v13h-3v-13z" />
    </svg>
  );
}
function IconPrev() {
  return (
    <svg width="22" height="22" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
      <path d="M7 6h2v12H7V6zm3.5 6 8.5 6V6l-8.5 6z" />
    </svg>
  );
}
function IconNext() {
  return (
    <svg width="22" height="22" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
      <path d="M15 6h2v12h-2V6zM5 18l8.5-6L5 6v12z" />
    </svg>
  );
}
function IconShuffle() {
  return (
    <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" aria-hidden="true">
      <path d="M16 3h5v5M4 20 21 3M21 16v5h-5M15 15l6 6M4 4l5 5" />
    </svg>
  );
}
function IconRepeat() {
  return (
    <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" aria-hidden="true">
      <path d="M17 2l4 4-4 4" />
      <path d="M3 11V9a4 4 0 0 1 4-4h14" />
      <path d="M7 22l-4-4 4-4" />
      <path d="M21 13v2a4 4 0 0 1-4 4H3" />
    </svg>
  );
}
function IconVolume({ muted }) {
  return (
    <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" aria-hidden="true">
      <path d="M11 5 6 9H2v6h4l5 4V5z" />
      {muted ? (
        <path d="M16 9l5 5M21 9l-5 5" />
      ) : (
        <>
          <path d="M15 9a4 4 0 0 1 0 6" />
          <path d="M18.5 5.5a8 8 0 0 1 0 13" />
        </>
      )}
    </svg>
  );
}
function IconMusicNote() {
  return (
    <svg width="22" height="22" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
      <path d="M9 3v12.26A2.5 2.5 0 1 0 10.5 17.5V8h8v7.26a2.5 2.5 0 1 0 1.5 2.24V3H9z" />
    </svg>
  );
}

export default function NowPlayingBar({
  track,
  isPlaying,
  currentTime,
  duration,
  volume,
  shuffle,
  repeat,
  onTogglePlay,
  onPrev,
  onNext,
  onSeek,
  onVolume,
  onToggleShuffle,
  onCycleRepeat,
}) {
  const progressMax = duration > 0 ? duration : 0;
  const progressValue = Math.min(currentTime, progressMax || 0);
  const pct = progressMax > 0 ? (progressValue / progressMax) * 100 : 0;

  return (
    <footer className="player-bar" aria-label="Now playing">
      <div className="player-left">
        <div className="player-art-wrap">
          {track ? (
            <img src={track.cover} alt="" className="player-art" />
          ) : (
            <div className="player-art-placeholder">
              <IconMusicNote />
            </div>
          )}
        </div>
        <div className="player-track-meta">
          <p className="player-title">{track ? track.title : "Not Playing"}</p>
          <p className="player-artist">{track ? track.artist : "Search for a song to start listening"}</p>
        </div>
      </div>

      <div className="player-center">
        <div className="player-controls">
          <button
            className={`control-btn small ${shuffle ? "active" : ""}`}
            onClick={onToggleShuffle}
            aria-label="Shuffle"
            aria-pressed={shuffle}
            title="Shuffle"
          >
            <IconShuffle />
          </button>
          <button className="control-btn" onClick={onPrev} aria-label="Previous" title="Previous">
            <IconPrev />
          </button>
          <button
            className="control-btn play-btn"
            onClick={onTogglePlay}
            aria-label={isPlaying ? "Pause" : "Play"}
            title={isPlaying ? "Pause" : "Play"}
          >
            {isPlaying ? <IconPause /> : <IconPlay />}
          </button>
          <button className="control-btn" onClick={onNext} aria-label="Next" title="Next">
            <IconNext />
          </button>
          <button
            className={`control-btn small ${repeat !== "off" ? "active" : ""}`}
            onClick={onCycleRepeat}
            aria-label={`Repeat: ${repeat}`}
            aria-pressed={repeat !== "off"}
            title={`Repeat: ${repeat}`}
          >
            <IconRepeat />
            {repeat === "one" && <span className="repeat-one-badge">1</span>}
          </button>
        </div>

        <div className="player-progress-row">
          <span className="player-time">{formatTime(progressValue)}</span>
          <div className="progress-track-wrap">
            <input
              type="range"
              className="progress-range"
              min={0}
              max={progressMax || 0}
              step={0.1}
              value={progressValue}
              onChange={onSeek}
              aria-label="Seek"
              style={{ "--progress": `${pct}%` }}
            />
          </div>
          <span className="player-time">{formatTime(progressMax || 0)}</span>
        </div>
      </div>

      <div className="player-right">
        <span className="volume-icon"><IconVolume muted={volume === 0} /></span>
        <input
          type="range"
          className="volume-range"
          min={0}
          max={1}
          step={0.01}
          value={volume}
          onChange={onVolume}
          aria-label="Volume"
          style={{ "--progress": `${volume * 100}%` }}
        />
      </div>
    </footer>
  );
}
