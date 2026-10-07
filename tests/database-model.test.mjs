import { strict as assert } from 'node:assert';
import { albumPosts } from '../web/database-model.js';
const data = { guest1: { publicaciones: [null, { message: 'Uno', createdAt: 10 }] }, guest2: { publicaciones: { 1: { message: 'Dos', createdAt: 20 }, 3: null } } };
assert.deepEqual(albumPosts(data).map(p => [p.id, p.message, p.createdAt]), [['guest1-1', 'Uno', 10], ['guest2-1', 'Dos', 20]]);
assert.deepEqual(albumPosts(null), []);
assert.deepEqual(albumPosts({ guest: { photoCount: 0 } }), []);
console.log('OK: publicaciones RTDB como arrays/objetos, claves distintas por invitado y álbum vacío.');
