import fs from 'node:fs/promises';
const file = process.argv[2];
if (!file) throw new Error('Uso: node scripts/configure.mjs firebase.config.local.json');
const { firebase, event } = JSON.parse(await fs.readFile(file, 'utf8'));
for (const key of ['apiKey', 'authDomain', 'projectId', 'appId', 'databaseURL', 'androidAppId', 'projectNumber']) {
  if (!firebase?.[key] || /COPIA_|TU_PROYECTO/.test(firebase[key])) throw new Error(`Completa firebase.${key}`);
}
for (const key of ['eventId', 'coupleNames', 'eventDate', 'hostContact', 'retention', 'termsVersion']) {
  if (typeof event?.[key] !== 'string' || !event[key].trim()) throw new Error(`Completa event.${key}`);
}
if (!/^[A-Za-z0-9_-]{1,64}$/.test(event.eventId)) throw new Error('eventId sólo admite letras, números, guion y guion bajo, hasta 64 caracteres.');
if (event.termsVersion !== '2026-10-07') throw new Error('El texto incluido en esta APK corresponde a 2026-10-07. Cambia el texto y su versión de forma coordinada.');
await fs.writeFile('app/src/main/assets/firebase-config.json', JSON.stringify({ ...firebase, ...event }, null, 2) + '\n');
// Identificadores públicos de la app Android registrada en la consola; nunca claves privadas.
await fs.writeFile('app/google-services.json', JSON.stringify({
  project_info: { project_number: firebase.projectNumber, firebase_url: firebase.databaseURL,
    project_id: firebase.projectId, storage_bucket: firebase.storageBucket },
  client: [{ client_info: { mobilesdk_app_id: firebase.androidAppId,
    android_client_info: { package_name: 'com.eduardo.album_eventos' } },
    oauth_client: [], api_key: [{ current_key: firebase.apiKey }],
    services: { appinvite_service: { other_platform_oauth_client: [] } } }], configuration_version: '1'
}, null, 2) + '\n');
await fs.writeFile('web/firebase-config.js', '// Configuración pública; nunca colocar claves de servicio aquí.\n' +
  `export const firebaseConfig = ${JSON.stringify(firebase, null, 2)};\nexport const eventConfig = ${JSON.stringify(event, null, 2)};\n`);
await fs.writeFile('firebase/event.json', JSON.stringify({ coupleNames: event.coupleNames, eventDate: event.eventDate,
  hostContact: event.hostContact, retention: event.retention, active: true, termsVersion: event.termsVersion }, null, 2) + '\n');
await fs.writeFile('firebase/realtime-seed.json', JSON.stringify({ Eventos: { [event.eventId]: {
  coupleNames: event.coupleNames, eventDate: event.eventDate, hostContact: event.hostContact,
  retention: event.retention, active: true, termsVersion: event.termsVersion
} } }, null, 2) + '\n');
console.log(`Configuración SDK Android/web preparada para ${event.eventId}. Metadatos: Eventos/${event.eventId}.`);
