import { initializeTestEnvironment, assertFails, assertSucceeds } from '@firebase/rules-unit-testing';
import { ref, set, get, update, remove, serverTimestamp } from 'firebase/database';
import fs from 'node:fs/promises';
import assert from 'node:assert/strict';
if (!process.env.FIREBASE_DATABASE_EMULATOR_HOST) throw new Error('Usa npm run test:database; nunca ejecutar contra datos reales.');
const env = await initializeTestEnvironment({ projectId: 'demo-album-bodas', database: { rules: await fs.readFile('firebase/database.rules.json', 'utf8') } });
const guest = env.authenticatedContext('guest', { email: 'guest@example.com' }).database();
const other = env.authenticatedContext('other').database();
const viewer = env.authenticatedContext('viewer').database();
const anon = env.unauthenticatedContext().database();
const legacy = env.authenticatedContext('legacy', { email: 'legacy@example.com' }).database();
let passed = 0;
async function check(label, run) { await run(); console.log('OK: ' + label); passed++; }
const path = 'Albumes/boda-test/guest';
const consent = () => ({ version: '2026-10-07', photoCount: 0, acceptedAt: serverTimestamp() });
const photo = () => ({ author: 'Invitado', message: 'Felicidades', imageBase64: '/9j/AA==', createdAt: serverTimestamp() });
const publish = (n, overrides = {}, extra) => {
  const values = { photoCount: n, [`publicaciones/${n}`]: { ...photo(), ...overrides } };
  if (extra) values[`publicaciones/${extra}`] = photo();
  return update(ref(guest, path), values);
};
try {
  await env.clearDatabase();
  await env.withSecurityRulesDisabled(async context => {
    await set(ref(context.database()), { Eventos: { 'boda-test': { active: true, termsVersion: '2026-10-07' } },
      Proyectores: { 'boda-test': { viewer: { enabled: true } } },
      Usuarios: { legacy: { uid: 'legacy', correo: 'legacy@example.com', createdAt: 1 } },
      Albumes: { 'boda-test': { legacy: { uid: 'legacy', version: '2026-10-07', acceptedAt: 1, photoCount: 1,
        publicaciones: { 1: { uid: 'legacy', author: 'Firma anterior', message: 'Foto anterior', imageBase64: '/9j/AA==', createdAt: 1 } } } } } });
  });
  await check('el evento necesita sesión', () => assertFails(get(ref(anon, 'Eventos/boda-test'))));
  await check('un invitado puede leer el evento', () => assertSucceeds(get(ref(guest, 'Eventos/boda-test'))));
  await check('el registro necesita nombre', () => assertFails(set(ref(guest, 'Usuarios/guest'), { correo: 'guest@example.com', createdAt: serverTimestamp() })));
  await check('no guardar un nombre vacío', () => assertFails(set(ref(guest, 'Usuarios/guest'), { nombre: '   ', correo: 'guest@example.com', createdAt: serverTimestamp() })));
  await check('perfil privado con nombre y sin UID duplicado', () => assertSucceeds(set(ref(guest, 'Usuarios/guest'), { nombre: 'Invitado', correo: 'guest@example.com', createdAt: serverTimestamp() })));
  await check('el nombre del perfil no cambia al publicar', () => assertFails(update(ref(guest, 'Usuarios/guest'), { nombre: 'Otro nombre' })));
  await check('no quitar el nombre obligatorio de un perfil', () => assertFails(remove(ref(guest, 'Usuarios/guest/nombre'))));
  await check('no guardar nombres de más de 60 caracteres', () => assertFails(update(ref(legacy, 'Usuarios/legacy'), { nombre: 'A'.repeat(61) })));
  await check('una cuenta anterior completa su nombre sin perder sus datos', () => assertSucceeds(update(ref(legacy, 'Usuarios/legacy'), { nombre: 'Invitado anterior' })));
  await check('un álbum anterior admite publicaciones con el nombre del perfil', () => assertSucceeds(update(ref(legacy, 'Albumes/boda-test/legacy'), {
    photoCount: 2, 'publicaciones/2': { ...photo(), author: 'Invitado anterior' }
  })));
  assert.equal((await get(ref(legacy, 'Albumes/boda-test/legacy/publicaciones/1/author'))).val(), 'Firma anterior');
  await check('otra cuenta no puede leer el perfil', () => assertFails(get(ref(other, 'Usuarios/guest'))));
  await check('no se guarda contraseña en el perfil', () => assertFails(update(ref(guest, 'Usuarios/guest'), { password: 'prohibida' })));
  await check('no publicar sin consentimiento', () => assertFails(publish(1)));
  await check('no aceptar versión antigua', () => assertFails(set(ref(guest, path), { ...consent(), version: 'old' })));
  await check('aceptación con hora del servidor', () => assertSucceeds(set(ref(guest, path), consent())));
  await check('foto y contador juntos', () => assertSucceeds(publish(1)));
  await check('no leer fotos ajenas', () => assertFails(get(ref(other, path))));
  await check('el mural exige permiso de proyección', () => assertFails(get(ref(guest, 'Albumes/boda-test'))));
  await check('la cuenta de proyección puede leer el álbum', () => assertSucceeds(get(ref(viewer, 'Albumes/boda-test'))));
  await check('no otorgarse permisos de proyección', () => assertFails(set(ref(guest, 'Proyectores/boda-test/guest'), { enabled: true })));
  await check('no crear dos fotos con un incremento', () => assertFails(publish(2, {}, 3)));
  await check('no incrementar sin foto', () => assertFails(update(ref(guest, path), { photoCount: 2 })));
  await check('no suplantar autor', () => assertFails(publish(2, { uid: 'other' })));
  await check('la firma debe coincidir con el nombre del perfil', () => assertFails(publish(2, { author: 'Nombre inventado' })));
  await check('no enviar imagen demasiado grande', () => assertFails(publish(2, { imageBase64: 'A'.repeat(240001) })));
  await check('no editar fotografías ya publicadas', () => assertFails(update(ref(guest, path + '/publicaciones/1'), { message: 'Cambio' })));
  for (let n = 2; n <= 10; n++) await assertSucceeds(publish(n));
  await check('máximo diez fotos en el álbum de un invitado', () => assertFails(publish(11)));
  assert.equal((await get(ref(guest, path + '/photoCount'))).val(), 10);
  await check('el invitado puede retirar su propio álbum', () => assertSucceeds(remove(ref(guest, path))));
  console.log(`${passed} pruebas Realtime Database aprobadas.`);
} finally { await env.cleanup(); }
