const wishes = [
  ['Lucía y Mateo', 'Que nunca les falten motivos para bailar juntos.'],
  ['La familia', 'Por una vida llena de abrazos y nuevas aventuras.'],
  ['Camila', 'El amor se celebra en los pequeños momentos. ¡Felicidades!'],
  ['Sus amigos', 'Hoy empieza nuestra historia favorita.'],
  ['María', 'Que cada día se sienta un poquito como hoy.'],
  ['Diego y Sofía', '¡Por todos los recuerdos que todavía están por venir!'],
  ['Los primos', 'Siempre juntos, siempre rodeados de cariño.'],
  ['Valentina', 'La felicidad les queda preciosa.'],
  ['Los abuelos', 'Que el respeto y la ternura sean siempre su hogar.'],
  ['Andrés', 'Por muchas más risas, viajes y atardeceres.'],
  ['La mesa 3', 'Una noche que guardaremos para siempre.'],
  ['Todos nosotros', '¡Vivan los novios! Con todo nuestro amor.']
];
export const demoPosts = wishes.map(([author, message], i) => ({
  id: `sample-${i}`, author, message, image: `samples/memory-${i + 1}.svg`, createdAt: Date.now() - i * 60000
}));
