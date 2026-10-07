import { eventConfig } from './firebase-config.js';
const candidate = new URLSearchParams(location.search).get('event') || eventConfig.eventId;
const event = /^[A-Za-z0-9_-]{1,64}$/.test(candidate) ? candidate : eventConfig.eventId;
document.querySelector('#couple').textContent = eventConfig.coupleNames;
document.querySelector('#event-id').textContent = `Invitación · ${event}`;
document.querySelector('#qr').src = `/qr.svg?event=${encodeURIComponent(event)}`;
const link = document.querySelector('#open-app');
link.href = `bodaalbum://event/${event}`;
// Chrome Android también puede abrir intents que especifican el paquete instalado.
if (/Android/i.test(navigator.userAgent)) link.href = `intent://event/${event}#Intent;scheme=bodaalbum;package=com.eduardo.album_eventos;end`;
document.querySelector('#print').addEventListener('click', () => print());
