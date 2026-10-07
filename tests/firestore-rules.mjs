import { initializeTestEnvironment, assertFails, assertSucceeds } from '@firebase/rules-unit-testing';
import { doc, getDoc, getDocs, collection, setDoc, writeBatch, serverTimestamp, deleteDoc } from 'firebase/firestore';
import fs from 'node:fs/promises';
import assert from 'node:assert/strict';

// Ejecutar sólo contra el emulador, nunca contra un proyecto real.
if (!process.env.FIRESTORE_EMULATOR_HOST) throw new Error('Ejecuta npm run test:rules para iniciar el emulador.');
const env = await initializeTestEnvironment({ projectId: 'demo-album-bodas', firestore: { rules: await fs.readFile('firebase/firestore.rules', 'utf8') } });
const event = 'boda-test'; const version = '2026-10-07';
const path = (...parts) => ['events', event, ...parts];
let passed = 0;
async function check(name, action) { await action(); console.log(`OK: ${name}`); passed++; }
try {
  await env.clearFirestore();
  await env.withSecurityRulesDisabled(async context => {
    await setDoc(doc(context.firestore(), ...path()), { active: true, termsVersion: version });
    await setDoc(doc(context.firestore(), ...path('projectors', 'viewer')), { enabled: true });
    await setDoc(doc(context.firestore(), ...path('projectors', 'disabled')), { enabled: false });
  });
  const guest = env.authenticatedContext('guest').firestore();
  const stranger = env.authenticatedContext('stranger').firestore();
  const viewer = env.authenticatedContext('viewer').firestore();
  const anonymous = env.unauthenticatedContext().firestore();
  const consent = doc(guest, ...path('consents', 'guest'));
  function publish(id, count, overrides = {}, extra) {
    const batch = writeBatch(guest);
    const fields = { uid: 'guest', author: 'Invitado', message: '¡Muchas felicidades!', imageBase64: '/9j/AA==', createdAt: serverTimestamp(), ...overrides };
    batch.set(doc(guest, ...path('posts', id)), fields);
    if (extra) batch.set(doc(guest, ...path('posts', extra)), fields);
    batch.update(consent, { photoCount: count, lastPostId: id });
    return batch.commit();
  }
  await check('sin sesión no se puede leer el evento', () => assertFails(getDoc(doc(anonymous, ...path()))));
  await check('sin consentimiento no se puede publicar', () => assertFails(publish('before', 1)));
  await check('no se puede aceptar un texto de otra versión', () => assertFails(setDoc(consent, { uid: 'guest', version: 'old', photoCount: 0, lastPostId: '', acceptedAt: serverTimestamp() })));
  await check('se registra el consentimiento con fecha de servidor', () => assertSucceeds(setDoc(consent, { uid: 'guest', version, photoCount: 0, lastPostId: '', acceptedAt: serverTimestamp() })));
  await check('una foto y su contador se guardan juntos', () => assertSucceeds(publish('first', 1)));
  await check('el invitado puede leer su foto', () => assertSucceeds(getDoc(doc(guest, ...path('posts', 'first')))));
  await check('otro invitado no puede leer esa foto', () => assertFails(getDoc(doc(stranger, ...path('posts', 'first')))));
  await check('el mural no es público', () => assertFails(getDocs(collection(anonymous, ...path('posts')))));
  await check('sólo una cuenta de proyección puede leer todo el mural', () => assertSucceeds(getDocs(collection(viewer, ...path('posts')))));
  await check('un permiso de proyección desactivado se rechaza', () => assertFails(getDocs(collection(env.authenticatedContext('disabled').firestore(), ...path('posts')))));
  await check('el invitado no puede listar fotos ajenas', () => assertFails(getDocs(collection(guest, ...path('posts')))));
  await check('no se pueden publicar dos fotos con un solo incremento', () => assertFails(publish('duplicate1', 2, {}, 'duplicate2')));
  await check('no se puede suplantar al autor', () => assertFails(publish('spoof', 2, { uid: 'stranger' })));
  await check('el tamaño de la fotografía se valida en servidor', () => assertFails(publish('large', 2, { imageBase64: 'A'.repeat(240001) })));
  await check('las felicitaciones tienen un límite', () => assertFails(publish('long', 2, { message: 'A'.repeat(281) })));
  await check('no se pueden crear permisos de proyección desde el cliente', () => assertFails(setDoc(doc(guest, ...path('projectors', 'guest')), { enabled: true })));
  for (let i = 2; i <= 10; i++) await assertSucceeds(publish(`photo-${i}`, i));
  await check('la undécima publicación se rechaza', () => assertFails(publish('eleven', 11)));
  await check('no se puede reiniciar el contador', () => assertFails(setDoc(consent, { uid: 'guest', version, photoCount: 0, lastPostId: '', acceptedAt: serverTimestamp() })));
  await check('un invitado puede retirar su propia foto', () => assertSucceeds(deleteDoc(doc(guest, ...path('posts', 'first')))));
  assert.equal((await getDoc(consent)).data().photoCount, 10);
  console.log(`${passed} comprobaciones de seguridad superadas.`);
} finally { await env.cleanup(); }
