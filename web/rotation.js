export function shuffle(items, random = Math.random) {
  const result = [...items];
  for (let i = result.length - 1; i > 0; i--) {
    const j = Math.floor(random() * (i + 1));
    [result[i], result[j]] = [result[j], result[i]];
  }
  return result;
}
export class AlbumRotation {
  constructor({ capacity = 8, idleMs = 25000, rotationMs = 14000, random = Math.random } = {}) {
    this.capacity = capacity; this.idleMs = idleMs; this.rotationMs = rotationMs; this.random = random;
    this.posts = []; this.visible = []; this.queue = []; this.lastArrival = 0; this.lastRotation = 0;
    this.paused = false; this.rotating = false;
  }
  update(posts, now = Date.now()) {
    const previous = new Set(this.posts.map(post => post.id));
    const added = posts.some(post => !previous.has(post.id));
    const deleted = this.posts.some(post => !posts.some(item => item.id === post.id));
    this.posts = [...posts].sort((a, b) => b.createdAt - a.createdAt || b.id.localeCompare(a.id));
    if (added || deleted || !this.visible.length) {
      this.visible = this.posts.slice(0, this.capacity).map(post => post.id);
      this.queue = []; this.rotating = false;
      if (added) { this.lastArrival = now; this.lastRotation = now; }
    }
    return [...this.visible];
  }
  resize(capacity) {
    this.capacity = Math.max(1, capacity); this.queue = []; this.rotating = false;
    this.visible = this.posts.slice(0, this.capacity).map(post => post.id);
    return [...this.visible];
  }
  tick(now = Date.now()) {
    if (this.paused || this.posts.length < this.capacity || now - this.lastArrival < this.idleMs ||
        (this.rotating && now - this.lastRotation < this.rotationMs)) return null;
    const ids = this.posts.map(post => post.id);
    if (!this.queue.length) this.queue = shuffle(ids, this.random);
    const next = this.queue.splice(0, this.capacity);
    if (next.length < this.capacity) {
      // Completa la pantalla y conserva los restantes para la siguiente rotación.
      const rest = shuffle(ids.filter(id => !next.includes(id)), this.random);
      next.push(...rest.splice(0, this.capacity - next.length));
      this.queue = rest;
    }
    if (next.length > 1 && next.every((id, index) => id === this.visible[index])) next.push(next.shift());
    this.visible = next; this.lastRotation = now; this.rotating = true;
    return [...next];
  }
}
