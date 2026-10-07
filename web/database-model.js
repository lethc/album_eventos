// Firebase convierte las claves numéricas consecutivas en arrays al leerlas.
export function albumPosts(albums) {
  return Object.entries(albums || {}).flatMap(([uid, album]) =>
    Object.entries(album?.publicaciones || {}).filter(([, post]) => post && typeof post === 'object')
      .map(([slot, post]) => ({ ...post, id: `${uid}-${slot}`, createdAt: Number(post.createdAt) || 0 }))
  );
}
