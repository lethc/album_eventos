import { test } from 'node:test';
import assert from 'node:assert/strict';
import { AlbumRotation } from '../web/rotation.js';
const posts = count => Array.from({ length: count }, (_, i) => ({ id: `p${i}`, createdAt: i + 1 }));
test('los nuevos recuerdos aparecen primero, de izquierda a derecha', () => {
  const wall = new AlbumRotation({ capacity: 4 });
  assert.deepEqual(wall.update(posts(6), 1000), ['p5', 'p4', 'p3', 'p2']);
  wall.tick(27000);
  assert.deepEqual(wall.update(posts(7), 30000), ['p6', 'p5', 'p4', 'p3']);
  assert.equal(wall.tick(54000), null);
});
test('sólo rota cuando está lleno y ha transcurrido el periodo sin publicaciones', () => {
  const wall = new AlbumRotation({ capacity: 4 });
  wall.update(posts(3), 1000); assert.equal(wall.tick(999999), null);
  wall.update(posts(4), 1000); assert.equal(wall.tick(25999), null);
  assert.equal(wall.tick(26000).length, 4); assert.equal(wall.tick(39999), null);
  assert.equal(wall.tick(40000).length, 4);
});
test('el ciclo vuelve a mostrar TODOS los recuerdos sin duplicados por pantalla', () => {
  for (const count of [4, 5, 11, 23, 100]) {
    const wall = new AlbumRotation({ capacity: 4 }); wall.update(posts(count), 1000);
    const seen = new Set();
    for (let now = 26000; seen.size < count && now < 26000 + count * 14000; now += 14000) {
      const frame = wall.tick(now); assert.equal(new Set(frame).size, 4); frame.forEach(id => seen.add(id));
    }
    assert.equal(seen.size, count);
  }
});
test('pausa, eliminación y cambio de tamaño mantienen un mural válido', () => {
  const wall = new AlbumRotation({ capacity: 4 }); wall.update(posts(8), 1000); wall.paused = true;
  assert.equal(wall.tick(999999), null); wall.paused = false;
  wall.update(posts(3), 10000); assert.deepEqual(wall.visible, ['p2', 'p1', 'p0']);
  assert.deepEqual(wall.resize(2), ['p2', 'p1']);
});
test('un cambio de mensaje no retrasa la rotación ni reinicia el orden', () => {
  const wall = new AlbumRotation({ capacity: 4 }); wall.update(posts(5), 1000);
  wall.update(posts(5).map(post => ({ ...post, message: 'nuevo texto' })), 24000);
  assert.ok(wall.tick(26000));
});
