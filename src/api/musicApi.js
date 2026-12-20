export function formatTime(seconds) {
  if (!Number.isFinite(seconds) || seconds < 0) return "0:00";
  const m = Math.floor(seconds / 60);
  const s = Math.floor(seconds % 60);
  return `${m}:${String(s).padStart(2, "0")}`;
}

function toText(value, fallback = "") {
  if (value == null) return fallback;
  if (typeof value === "string") return value;
  if (typeof value === "number") return String(value);
  if (typeof value === "object") {
    if (typeof value.text === "string") return value.text;
    if (typeof value.toString === "function") {
      const s = value.toString();
      if (s && s !== "[object Object]") return s;
    }
  }
  return fallback;
}

export function normalizeTrack(item) {
  if (!item || !item.id) return null;
  const id = toText(item.id);
  if (!id) return null;
  return {
    id,
    title: toText(item.title, "Untitled"),
    artist: toText(item.artist, "Unknown Artist"),
    album: toText(item.album, ""),
    duration: Number(item.duration) || 0,
    durationText: toText(item.durationText, ""),
    cover: toText(item.cover, `https://i.ytimg.com/vi/${id}/hqdefault.jpg`),
    audio: `/api/stream/${encodeURIComponent(id)}`,
  };
}

export async function searchMusic(query, signal) {
  const q = String(query || "").trim();
  if (!q) return [];
  const res = await fetch(`/api/search?q=${encodeURIComponent(q)}`, { signal });
  if (!res.ok) {
    const msg = await safeMessage(res);
    throw new Error(msg || `Search failed (${res.status})`);
  }
  const data = await res.json();
  return (data.results || []).map(normalizeTrack).filter(Boolean);
}

export async function getBrowse(signal) {
  const res = await fetch(`/api/browse`, { signal });
  if (!res.ok) {
    const msg = await safeMessage(res);
    throw new Error(msg || `Browse failed (${res.status})`);
  }
  const data = await res.json();
  const sections = (data.sections || []).map((section, idx) => {
    const title = toText(section.title, "Recommended");
    return {
      id: `section-${idx}-${slug(title || "section")}`,
      title,
      items: (section.items || []).map(normalizeTrack).filter(Boolean),
    };
  }).filter((s) => s.items.length > 0);
  return sections;
}

async function safeMessage(res) {
  try {
    const data = await res.json();
    return data.message || data.error;
  } catch {
    return null;
  }
}

function slug(str) {
  return String(str).toLowerCase().replace(/[^a-z0-9]+/g, "-").replace(/(^-|-$)/g, "").slice(0, 32);
}
