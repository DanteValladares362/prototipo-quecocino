const express = require('express');
const { ObjectId } = require('mongodb');
const { query, getTidbPool } = require('../db/tidb');
const { getMongoDb } = require('../db/mongo');
const { requireAuth } = require('../middleware/auth');
const {
  enrichRecipe,
  formatPantryRow,
  ingredientsMatch,
  normalizeText
} = require('../utils/helpers');

const router = express.Router();
router.use(requireAuth);

function matchTimeFilter(tiempoMin, tiempoFilter) {
  if (!tiempoFilter) return true;
  if (tiempoFilter === '<15') return tiempoMin < 15;
  if (tiempoFilter === '15-30') return tiempoMin >= 15 && tiempoMin <= 30;
  if (tiempoFilter === '30-60') return tiempoMin > 30 && tiempoMin <= 60;
  if (tiempoFilter === '>60') return tiempoMin > 60;
  return true;
}

function matchAvailabilityFilter(receta, dispFilter) {
  if (!dispFilter || dispFilter === 'todas') return true;
  if (dispFilter === 'tengo_todo') return receta.faltanCount === 0;
  if (dispFilter === 'faltan_pocos') return receta.faltanCount >= 1 && receta.faltanCount <= 2;
  if (dispFilter === 'coincide') return receta.tienenCount > 0;
  return true;
}

// Contexto opcional de TiDB: si TiDB cae, /recipes NO falla, solo omite cruce con despensa
async function loadOptionalTidbContext(userId) {
  try {
    const [pantryRows, favRows] = await Promise.all([
      query('SELECT * FROM pantry_items WHERE user_id = ?', [userId]),
      query('SELECT recipe_id FROM favorites WHERE user_id = ?', [userId])
    ]);
    return {
      pantry: pantryRows.map(formatPantryRow),
      favSet: new Set(favRows.map((f) => String(f.recipe_id))),
      tidbDisponible: true
    };
  } catch (err) {
    console.warn('[Aislamiento] TiDB no disponible al enriquecer recetas:', err.message);
    return { pantry: [], favSet: new Set(), tidbDisponible: false };
  }
}

router.get('/', async (req, res) => {
  // 1. MongoDB es obligatorio para /recipes: si cae MongoDB, falla este módulo
  let docs;
  try {
    const mongoDb = await getMongoDb();
    docs = await mongoDb.collection('recipes').find({}).toArray();
  } catch (err) {
    console.error('GET /recipes (MongoDB caído):', err.message);
    return res.status(503).json({
      error: 'El servicio de recetas (MongoDB) no está disponible en este momento.'
    });
  }

  // 2. Enriquecimiento opcional desde TiDB
  const { pantry, favSet, tidbDisponible } = await loadOptionalTidbContext(req.user.id);

  const q = normalizeText(req.query.q || '');
  const categoria = String(req.query.categoria || 'Todas');
  const tiempo = String(req.query.tiempo || '');
  const dificultad = String(req.query.dificultad || 'Todas');
  const disponibilidad = String(req.query.disponibilidad || 'todas');

  let recetas = docs.map((doc) => enrichRecipe(doc, pantry, favSet));

  if (q) {
    recetas = recetas.filter((r) => {
      const titleHit = normalizeText(r.titulo).includes(q);
      const ingHit = r.ingredientes.some((i) => normalizeText(i.nombre).includes(q));
      return titleHit || ingHit;
    });
  }
  if (categoria !== 'Todas') {
    recetas = recetas.filter((r) => normalizeText(r.categoria) === normalizeText(categoria));
  }
  if (tiempo) {
    recetas = recetas.filter((r) => matchTimeFilter(r.tiempoMin, tiempo));
  }
  if (dificultad !== 'Todas') {
    recetas = recetas.filter((r) => normalizeText(r.dificultad) === normalizeText(dificultad));
  }
  if (disponibilidad !== 'todas') {
    recetas = recetas.filter((r) => matchAvailabilityFilter(r, disponibilidad));
  }

  recetas.sort((a, b) => a.faltanCount - b.faltanCount || a.tiempoMin - b.tiempoMin);

  return res.json({
    recetas,
    fuente_recetas: 'mongodb',
    despensa_vinculada: tidbDisponible
  });
});

router.get('/:id', async (req, res) => {
  const { id } = req.params;
  if (!ObjectId.isValid(id)) {
    return res.status(400).json({ error: 'ID de receta inválido' });
  }

  let doc;
  try {
    const mongoDb = await getMongoDb();
    doc = await mongoDb.collection('recipes').findOne({ _id: new ObjectId(id) });
  } catch (err) {
    console.error('GET /recipes/:id (MongoDB caído):', err.message);
    return res.status(503).json({
      error: 'El servicio de recetas (MongoDB) no está disponible en este momento.'
    });
  }

  if (!doc) {
    return res.status(404).json({ error: 'Receta no encontrada' });
  }

  const { pantry, favSet } = await loadOptionalTidbContext(req.user.id);
  return res.json({ receta: enrichRecipe(doc, pantry, favSet) });
});

router.post('/:id/finish', async (req, res) => {
  const { id } = req.params;
  if (!ObjectId.isValid(id)) {
    return res.status(400).json({ error: 'ID de receta inválido' });
  }

  // Obtener receta desde MongoDB (falla solo si MongoDB cae)
  let doc;
  let mongoDb;
  try {
    mongoDb = await getMongoDb();
    doc = await mongoDb.collection('recipes').findOne({ _id: new ObjectId(id) });
  } catch (err) {
    console.error('POST /recipes/:id/finish (MongoDB caído):', err.message);
    return res.status(503).json({ error: 'No se pudo consultar la receta en MongoDB' });
  }

  if (!doc) {
    return res.status(404).json({ error: 'Receta no encontrada' });
  }

  const estrellas = Math.min(5, Math.max(1, Number(req.body?.estrellas || 5)));
  const tiempoRealMin = Number(req.body?.tiempoRealMin || doc.tiempo_min || 20);
  const descontados = [];
  const caducabanPronto = [];
  let despensaActualizada = false;

  // Descuento en TiDB aislado: si TiDB cae, no tumba el historial en MongoDB
  let conn;
  try {
    conn = await getTidbPool().getConnection();
    const [pantryRows] = await conn.execute(
      'SELECT * FROM pantry_items WHERE user_id = ?',
      [req.user.id]
    );
    const [settingsRows] = await conn.execute(
      'SELECT agotados_activa FROM notification_settings WHERE user_id = ? LIMIT 1',
      [req.user.id]
    );
    const agotadosActiva = settingsRows.length === 0 ? true : Boolean(settingsRows[0].agotados_activa);
    const formattedPantry = pantryRows.map(formatPantryRow);

    await conn.beginTransaction();

    for (const ing of doc.ingredientes || []) {
      const match = formattedPantry.find((p) => ingredientsMatch(p.nombre, ing.nombre));
      if (!match) continue;

      if (match.diasRestantes !== null && match.diasRestantes <= 5) {
        caducabanPronto.push(match.nombre);
      }

      const recetaUnidad = normalizeText(ing.unidad || '');
      const pantryUnidad = normalizeText(match.unidad || '');
      let resta = 1;
      let etiquetaDescuento = `${ing.cantidad} ${ing.unidad}`;

      if (recetaUnidad === pantryUnidad || (recetaUnidad.startsWith('pieza') && pantryUnidad.startsWith('pieza'))) {
        resta = Math.max(1, Number(ing.cantidad || 1));
      } else if (pantryUnidad === 'g' && recetaUnidad === 'g') {
        resta = Math.max(1, Number(ing.cantidad || 50));
      } else if (pantryUnidad === 'ml' && recetaUnidad === 'ml') {
        resta = Math.max(1, Number(ing.cantidad || 50));
      } else {
        etiquetaDescuento = `1 ${match.unidad}`;
      }

      const nuevaCantidad = match.cantidad - resta;
      descontados.push({ nombre: match.nombre, descontado: etiquetaDescuento });

      if (nuevaCantidad <= 0) {
        await conn.execute('DELETE FROM pantry_items WHERE id = ? AND user_id = ?', [match.id, req.user.id]);
        if (agotadosActiva) {
          await conn.execute(
            'INSERT INTO notifications (user_id, tipo, titulo, mensaje, accion_texto, accion_ruta, leida) VALUES (?, ?, ?, ?, ?, ?, 0)',
            [
              req.user.id,
              'despensa',
              `Se te acabó: ${match.nombre}`,
              'Agrégalo a tu lista para el súper.',
              'Ver despensa',
              'despensa'
            ]
          );
        }
      } else {
        await conn.execute('UPDATE pantry_items SET cantidad = ? WHERE id = ? AND user_id = ?', [
          nuevaCantidad,
          match.id,
          req.user.id
        ]);
      }
    }

    await conn.commit();
    despensaActualizada = true;
  } catch (tidbErr) {
    if (conn) await conn.rollback().catch(() => {});
    console.warn('[Aislamiento] No se descontó despensa en TiDB al finalizar receta:', tidbErr.message);
  } finally {
    if (conn) conn.release();
  }

  await mongoDb.collection('cooking_history').insertOne({
    user_id: req.user.id,
    recipe_id: String(doc._id),
    titulo: doc.titulo,
    estrellas,
    tiempo_real_min: tiempoRealMin,
    descontados,
    caducaban_pronto: caducabanPronto,
    created_at: new Date().toISOString()
  });

  return res.json({
    mensaje: '¡Buen provecho!',
    titulo: doc.titulo,
    tiempoRealMin,
    descontados,
    caducabanPronto,
    despensaActualizada
  });
});

module.exports = router;
