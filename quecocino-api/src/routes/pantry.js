const express = require('express');
const { query, getTidbPool } = require('../db/tidb');
const { getMongoDb } = require('../db/mongo');
const { requireAuth } = require('../middleware/auth');
const { formatPantryRow, inferImageKey, normalizeText } = require('../utils/helpers');

const router = express.Router();
router.use(requireAuth);

const VALID_CATEGORIES = new Set(['Verdura', 'Fruta', 'LÃ¡cteos', 'Carnes', 'Enlatados', 'Otros']);

function cleanCategory(cat) {
  return VALID_CATEGORIES.has(cat) ? cat : 'Otros';
}

async function resolveCatalogEntry(nombre) {
  try {
    const db = await getMongoDb();
    const norm = normalizeText(nombre);
    return await db.collection('ingredient_catalog').findOne({
      $or: [{ nombre_normalizado: norm }, { sinonimos: norm }]
    });
  } catch {
    return null;
  }
}

router.get('/', async (req, res) => {
  try {
    const rows = await query(
      `SELECT id, nombre, cantidad, unidad, categoria, caducidad, origen, imagen_key
       FROM pantry_items
       WHERE user_id = ?
       ORDER BY (caducidad IS NULL) ASC, caducidad ASC, id ASC`,
      [req.user.id]
    );

    let items = rows.map(formatPantryRow);
    if (req.query.expiring === 'true') {
      items = items.filter((item) => item.diasRestantes !== null && item.diasRestantes <= 5);
    }

    return res.json({ items });
  } catch (err) {
    console.error('GET /pantry error:', err);
    return res.status(500).json({ error: 'Error al consultar la despensa en TiDB' });
  }
});

router.post('/', async (req, res) => {
  try {
    const nombre = String(req.body?.nombre || '').trim();
    const cantidad = Math.max(1, Number(req.body?.cantidad || 1));
    const unidad = String(req.body?.unidad || 'piezas').trim() || 'piezas';
    const categoria = cleanCategory(String(req.body?.categoria || 'Otros'));
    const caducidad = req.body?.caducidad ? String(req.body.caducidad).slice(0, 10) : null;
    const origen = req.body?.origen === 'escaner' ? 'escaner' : 'manual';

    if (!nombre) {
      return res.status(400).json({ error: 'El nombre del ingrediente es obligatorio' });
    }

    const catalog = await resolveCatalogEntry(nombre);
    const imagenKey = catalog?.imagen_key || inferImageKey(nombre);

    const result = await query(
      `INSERT INTO pantry_items (user_id, nombre, cantidad, unidad, categoria, caducidad, origen, imagen_key)
       VALUES (?, ?, ?, ?, ?, ?, ?, ?)`,
      [req.user.id, nombre, cantidad, unidad, categoria, caducidad, origen, imagenKey]
    );

    const rows = await query('SELECT * FROM pantry_items WHERE id = ? LIMIT 1', [result.insertId]);
    return res.status(201).json({ item: formatPantryRow(rows[0]) });
  } catch (err) {
    console.error('POST /pantry error:', err);
    return res.status(500).json({ error: 'No se pudo agregar el ingrediente' });
  }
});

router.patch('/:id', async (req, res) => {
  try {
    const id = Number(req.params.id);
    const existing = await query(
      'SELECT * FROM pantry_items WHERE id = ? AND user_id = ? LIMIT 1',
      [id, req.user.id]
    );
    if (existing.length === 0) {
      return res.status(404).json({ error: 'Ingrediente no encontrado' });
    }

    const nombre = String(req.body?.nombre || existing[0].nombre).trim();
    const cantidad = Math.max(1, Number(req.body?.cantidad ?? existing[0].cantidad));
    const unidad = String(req.body?.unidad || existing[0].unidad || 'piezas').trim();
    const categoria = cleanCategory(String(req.body?.categoria || existing[0].categoria));
    const caducidad = req.body?.caducidad === null
      ? null
      : String(req.body?.caducidad || existing[0].caducidad || '').slice(0, 10) || null;
    const imagenKey = inferImageKey(nombre);

    await query(
      `UPDATE pantry_items
       SET nombre = ?, cantidad = ?, unidad = ?, categoria = ?, caducidad = ?, imagen_key = ?
       WHERE id = ? AND user_id = ?`,
      [nombre, cantidad, unidad, categoria, caducidad, imagenKey, id, req.user.id]
    );

    const updated = await query('SELECT * FROM pantry_items WHERE id = ? LIMIT 1', [id]);
    return res.json({ item: formatPantryRow(updated[0]) });
  } catch (err) {
    console.error('PATCH /pantry/:id error:', err);
    return res.status(500).json({ error: 'No se pudo actualizar el ingrediente' });
  }
});

router.delete('/:id', async (req, res) => {
  try {
    const id = Number(req.params.id);
    await query('DELETE FROM pantry_items WHERE id = ? AND user_id = ?', [id, req.user.id]);
    return res.json({ ok: true });
  } catch (err) {
    console.error('DELETE /pantry/:id error:', err);
    return res.status(500).json({ error: 'No se pudo eliminar el ingrediente' });
  }
});

router.post('/bulk', async (req, res) => {
  const items = Array.isArray(req.body) ? req.body : req.body?.items;
  if (!Array.isArray(items) || items.length === 0) {
    return res.status(400).json({ error: 'EnvÃ­a al menos un ingrediente' });
  }

  const conn = await getTidbPool().getConnection();
  try {
    const [mRows] = await conn.execute(
      'SELECT id, es_premium, escaneos_hoy, fecha_escaneos, limite_escaneos FROM memberships WHERE user_id = ? LIMIT 1',
      [req.user.id]
    );
    const today = new Date().toISOString().slice(0, 10);
    if (mRows.length > 0) {
      const m = mRows[0];
      const sameDay = String(m.fecha_escaneos || '').slice(0, 10) === today;
      const usedToday = sameDay ? Number(m.escaneos_hoy || 0) : 0;
      const limit = Number(m.limite_escaneos || (m.es_premium ? 30 : 5));
      if (usedToday >= limit) {
        return res.status(429).json({
          error: `Alcanzaste tu lÃ­mite diario de ${limit} escaneos. Actualiza a Premium para obtener 30 escaneos diarios.`
        });
      }
    }

    await conn.beginTransaction();
    let guardados = 0;

    for (const raw of items) {
      const nombre = String(raw?.nombre || '').trim();
      if (!nombre) continue;

      const cantidad = Math.max(1, Number(raw?.cantidad || 1));
      const catalog = await resolveCatalogEntry(nombre);
      const categoria = cleanCategory(String(raw?.categoria || catalog?.categoria || 'Otros'));
      const unidad = String(raw?.unidad || catalog?.unidad_default || 'piezas');
      const imagenKey = catalog?.imagen_key || inferImageKey(nombre);
      const diasDefault = Number(catalog?.dias_caducidad_default || 7);

      const [existing] = await conn.execute(
        'SELECT id, cantidad FROM pantry_items WHERE user_id = ? AND LOWER(nombre) = LOWER(?) LIMIT 1',
        [req.user.id, nombre]
      );

      if (existing.length > 0) {
        await conn.execute(
          'UPDATE pantry_items SET cantidad = cantidad + ? WHERE id = ?',
          [cantidad, existing[0].id]
        );
      } else {
        await conn.execute(
          `INSERT INTO pantry_items (user_id, nombre, cantidad, unidad, categoria, caducidad, origen, imagen_key)
           VALUES (?, ?, ?, ?, ?, DATE_ADD(CURRENT_DATE, INTERVAL ? DAY), ?, ?)`,
          [req.user.id, nombre, cantidad, unidad, categoria, diasDefault, 'escaner', imagenKey]
        );
      }
      guardados += 1;
    }

    await conn.execute(
      `UPDATE memberships
       SET escaneos_hoy = IF(fecha_escaneos = CURRENT_DATE, escaneos_hoy + 1, 1),
           fecha_escaneos = CURRENT_DATE
       WHERE user_id = ?`,
      [req.user.id]
    );

    await conn.commit();

    // Registro opcional del escaneo en MongoDB (no bloqueante)
    try {
      const mongoDb = await getMongoDb();
      await mongoDb.collection('ai_scans').insertOne({
        user_id: req.user.id,
        origen: 'escaner',
        modelo_ia: 'gemini-2.5-flash',
        ingredientes_detectados: items,
        guardados_en_tidb: true,
        created_at: new Date().toISOString()
      });
    } catch (mongoErr) {
      console.warn('No se pudo registrar ai_scan en MongoDB:', mongoErr.message);
    }

    return res.json({ guardados });
  } catch (err) {
    await conn.rollback().catch(() => {});
    console.error('POST /pantry/bulk error:', err);
    return res.status(500).json({ error: 'Error al guardar ingredientes escaneados' });
  } finally {
    conn.release();
  }
});

router.post('/shopping-list', async (req, res) => {
  try {
    const nombre = String(req.body?.nombre || '').trim();
    const cantidad = Math.max(1, Number(parseFloat(String(req.body?.cantidad || '1')) || 1));
    if (!nombre) {
      return res.status(400).json({ error: 'Nombre requerido' });
    }

    await query(
      'INSERT INTO shopping_list (user_id, nombre, cantidad, comprado) VALUES (?, ?, ?, 0)',
      [req.user.id, nombre, cantidad]
    );

    return res.status(201).json({ ok: true });
  } catch (err) {
    console.error('POST /pantry/shopping-list error:', err);
    return res.status(500).json({ error: 'No se pudo agregar a la lista de compras' });
  }
});

module.exports = router;
