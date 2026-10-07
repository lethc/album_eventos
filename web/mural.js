import { firebaseConfig, eventConfig } from './firebase-config.js';
import { AlbumRotation } from './rotation.js';
import { demoPosts } from './demo.js';
import { albumPosts } from './database-model.js';

const $ = selector => document.querySelector(selector);
const params = new URLSearchParams(location.search);
const demo = params.get('demo') === '1';
const candidate = params.get('event') || eventConfig.eventId;
const eventId = /^[A-Za-z0-9_-]{1,64}$/.test(candidate) ? candidate : eventConfig.eventId;
const model = new AlbumRotation({ idleMs: Math.max(10, eventConfig.idleSeconds) * 1000, rotationMs: Math.max(8, eventConfig.rotationSeconds) * 1000 });
let posts = [], unsubscribe, auth, db, api, toastTimer;
const reducedMotion = matchMedia('(prefers-reduced-motion: reduce)');
$('#couple').textContent = eventConfig.coupleNames;
$('#event-date').textContent = eventConfig.eventDate;
$('#qr').src = `/qr.svg?event=${encodeURIComponent(eventId)}`;
$('#join-link').href = `join?event=${encodeURIComponent(eventId)}`;

function connection(text, warning = false) { $('#connection').textContent = text; $('#connection').classList.toggle('warning', warning); }
function toast(text) {
  clearTimeout(toastTimer); $('#toast').textContent = text; $('#toast').hidden = false;
  toastTimer = setTimeout(() => { $('#toast').hidden = true; }, 5000);
}
function capacity() {
  const rect = $('#wall').getBoundingClientRect();
  const columns = Math.max(1, Math.min(6, Math.floor(rect.width / (innerWidth <= 600 ? 150 : 245))));
  const rows = Math.max(1, Math.min(3, Math.floor(rect.height / (innerWidth <= 600 ? 220 : 260))));
  $('#wall').style.setProperty('--cols', columns); $('#wall').style.setProperty('--rows', rows);
  return columns * rows;
}
function card(post) {
  const figure = document.createElement('figure'); figure.className = 'card'; figure.dataset.id = post.id;
  const wrap = document.createElement('div'); wrap.className = 'photo-wrap';
  const image = document.createElement('img'); image.alt = `Recuerdo compartido por ${post.author}`;
  image.src = post.image || `data:image/jpeg;base64,${post.imageBase64}`;
  image.addEventListener('error', () => { image.alt = 'La imagen no pudo mostrarse'; });
  wrap.append(image);
  const caption = document.createElement('figcaption');
  const message = document.createElement('p'); message.className = 'message'; message.textContent = post.message;
  message.title = post.message;
  const signature = document.createElement('p'); signature.className = 'signature'; signature.textContent = `CON CARIÑO, ${post.author}`;
  caption.append(message, signature); figure.append(wrap, caption); return figure;
}
function render(ids, animate = true) {
  const wall = $('#wall');
  const old = new Map([...wall.querySelectorAll('.card')].map(el => [el.dataset.id, { el, rect: el.getBoundingClientRect() }]));
  for (const { el } of old.values()) el.getAnimations().forEach(animation => animation.cancel());
  const visible = new Set(ids);
  for (const [id, { el }] of old) if (!visible.has(id)) el.remove();
  ids.forEach(id => {
    const post = posts.find(post => post.id === id); if (!post) return;
    const element = old.get(id)?.el || card(post);
    element.classList.toggle('latest', !model.rotating && post.id === posts[0]?.id);
    // Firebase puede modificar/eliminar una publicación sin crear una nueva.
    element.querySelector('.message').textContent = post.message;
    element.querySelector('.signature').textContent = `CON CARIÑO, ${post.author}`;
    wall.append(element);
  });
  $('#empty').hidden = ids.length > 0;
  $('#total').textContent = `${posts.length} ${posts.length === 1 ? 'recuerdo' : 'recuerdos'} con amor`;
  if (animate && !reducedMotion.matches) requestAnimationFrame(() => {
    wall.querySelectorAll('.card').forEach((el, index) => {
      const previous = old.get(el.dataset.id)?.rect;
      const next = el.getBoundingClientRect();
      if (previous) el.animate([
        { transform: `translate(${previous.left - next.left}px,${previous.top - next.top}px) rotate(-1deg)` },
        { transform: 'translate(0,0) rotate(0)' }
      ], { duration: 1100, easing: 'cubic-bezier(.22,.7,.15,1)', delay: index * 28 });
      else el.animate([{ opacity: 0, transform: 'translateY(24px) rotate(-2deg)' }, { opacity: 1, transform: 'translateY(0) rotate(0)' }],
        { duration: 850, easing: 'cubic-bezier(.22,.7,.15,1)', delay: index * 35 });
    });
  });
}
function update(incoming) {
  posts = incoming.filter(post => post.createdAt > 0).sort((a, b) => b.createdAt - a.createdAt || b.id.localeCompare(a.id));
  render(model.update(posts));
  if (!model.rotating && !model.paused) $('#rotation-label').textContent = 'Cada instante merece volver a verse';
}
let resizeTimer;
addEventListener('resize', () => {
  clearTimeout(resizeTimer); resizeTimer = setTimeout(() => render(model.resize(capacity()), false), 150);
});
model.resize(capacity());
setInterval(() => {
  if (document.hidden || $('#setup').open) return;
  const ids = model.tick();
  if (ids) { render(ids); $('#rotation-label').textContent = 'Volvemos a los momentos que nos hicieron sonreír'; }
}, 1000);
$('#pause').addEventListener('click', () => {
  model.paused = !model.paused; $('#pause').textContent = model.paused ? 'Reanudar movimiento' : 'Pausar movimiento';
  $('#pause').setAttribute('aria-pressed', String(model.paused));
  $('#rotation-label').textContent = model.paused ? 'Movimiento pausado · seguimos recibiendo recuerdos' : 'Cada instante merece volver a verse';
});
$('#fullscreen').addEventListener('click', async () => {
  try { if (document.fullscreenElement) await document.exitFullscreen(); else await document.documentElement.requestFullscreen(); }
  catch { toast('El navegador no permitió activar la pantalla completa.'); }
});
$('#invite').addEventListener('click', () => $('#qr-dialog').showModal());
$('#close-qr').addEventListener('click', () => $('#qr-dialog').close());
$('#setup').addEventListener('cancel', event => event.preventDefault());
addEventListener('offline', () => connection('Sin conexión · recuerdos guardados en pantalla', true));
addEventListener('online', () => { if (!demo) connection('Reconectando al álbum'); });

if (demo) {
  connection('Demostración · ilustraciones'); $('#demo-add').hidden = false;
  update(demoPosts);
  $('#demo-add').addEventListener('click', () => {
    const sample = demoPosts[Math.floor(Math.random() * demoPosts.length)];
    update([{ ...sample, id: `arrival-${Date.now()}`, createdAt: Date.now() }, ...posts]);
    $('#rotation-label').textContent = 'Un nuevo recuerdo acaba de llegar';
  });
} else {
  $('#setup').showModal();
  if (!firebaseConfig.apiKey || !firebaseConfig.projectId) {
    $('#login-form').hidden = true;
    $('#setup-description').textContent = 'El álbum está listo para conectar a Firebase. Mientras los anfitriones lo configuran, puedes explorar el mural de muestra.';
    connection('Pendiente de configurar', true);
  } else startFirebase().catch(() => { $('#login-error').textContent = 'No pudimos conectar con Firebase. Comprueba Internet y la configuración del proyecto.'; });
}
async function startFirebase() {
  const [appApi, authApi, databaseApi] = await Promise.all([
    import('https://www.gstatic.com/firebasejs/11.10.0/firebase-app.js'),
    import('https://www.gstatic.com/firebasejs/11.10.0/firebase-auth.js'),
    import('https://www.gstatic.com/firebasejs/11.10.0/firebase-database.js')
  ]);
  const app = appApi.initializeApp(firebaseConfig); auth = authApi.getAuth(app); db = databaseApi.getDatabase(app); api = { ...authApi, ...databaseApi };
  // La cuenta de proyección permanece sólo durante la sesión del navegador.
  await api.setPersistence(auth, api.browserSessionPersistence);
  $('#login-form').addEventListener('submit', async event => {
    event.preventDefault(); const button = $('#login-form button'); button.disabled = true; $('#login-error').textContent = '';
    try { await api.signInWithEmailAndPassword(auth, $('#email').value.trim(), $('#password').value); }
    catch { $('#login-error').textContent = 'No pudimos iniciar sesión. Revisa el correo, la contraseña y tu conexión.'; }
    finally { button.disabled = false; $('#password').value = ''; }
  });
  $('#logout').addEventListener('click', () => api.signOut(auth));
  let authRevision = 0;
  api.onAuthStateChanged(auth, async user => {
    const generation = ++authRevision;
    unsubscribe?.(); unsubscribe = undefined;
    if (!user) { update([]); $('#logout').hidden = true; connection('Álbum privado', true); if (!$('#setup').open) $('#setup').showModal(); return; }
    try {
      const viewer = await api.get(api.ref(db, `Proyectores/${eventId}/${user.uid}`));
      if (!viewer.exists() || viewer.val().enabled !== true) throw new Error('viewer');
      const event = await api.get(api.ref(db, `Eventos/${eventId}`));
      if (!event.exists()) throw new Error('event');
      if (generation !== authRevision) return;
      $('#couple').textContent = event.val().coupleNames || eventConfig.coupleNames;
      $('#event-date').textContent = event.val().eventDate || eventConfig.eventDate;
      $('#setup').close(); $('#logout').hidden = false;
      const stopPhotos = api.onValue(api.ref(db, `Albumes/${eventId}`), snapshot => {
        update(albumPosts(snapshot.val()));
      }, () => { connection('Conexión interrumpida', true); toast('No pudimos leer el álbum. Revisa Internet y los permisos de proyección.'); });
      const stopConnection = api.onValue(api.ref(db, '.info/connected'), snapshot => {
        connection(snapshot.val() ? 'Recuerdos en vivo' : 'Reconectando · copia en pantalla', !snapshot.val());
      });
      unsubscribe = () => { stopPhotos(); stopConnection(); };
    } catch {
      if (generation !== authRevision) return;
      $('#login-error').textContent = `No pudimos abrir el mural. Revisa la conexión y autoriza en Realtime Database: Proyectores/${eventId}/${user.uid}/enabled = true (booleano). UID: ${user.uid}`;
      await api.signOut(auth);
    }
  });
}
