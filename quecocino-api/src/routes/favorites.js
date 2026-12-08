const express = require('express');
const { ObjectId } = require('mongodb');
const { query } = require('../db/tidb');
const { getMongoDb } = require('../db/mongo');
const { requireAuth } = require('../middleware/auth');
const { enrichRecipe, formatPantryRow } = require('../utils/helpers');

const router = express.Router();
router.use(requireAuth);

router.get('/', async (req, res) => {
  // 1. TiDB es dueño de los IDs favoritos y la despensa: si TiDB cae, falla este endpoint
  let favRows;
  let pantryRows;
  try {
    [favRows, pantryRows] = await Promise.all([
      query('SELECT recipe_id FROM favorites WHERE user_id = ? ORDER BY created_at DESC', [req.user.id]),
      query('SELECT * FROM pantry_items WHERE user_id = ?', [req.user.id])
    ]);
  } catch (err) {
    console.error('GET /favorites (TiDB caído):', err.message);
    return res.status(503).json({ error: 'El servicio de favoritos (TiDB) no está disponible' });
  }

  const favIds = favRows.map((f) => String(f.recipe_id));
  if (favIds.length === 0) {
    return res.json({ favoritos: [] });
  }

  const objectIds = favIds.filter((id) => ObjectId.isValid(id)).map((id) => new ObjectId(id));
  if (objectIds.length === 0) {
    return res.json({ favoritos: [] });
  }

  // 2. MongoDB provee el detalle de las recetas favoritas: si MongoDB cae, falla el detalle de recetas
  try {
    const mongoDb = await getMongoDb();
    const recipeDocs = await mongoDb
      .collection('recipes')
      .find({ _id: { $in: objectIds } })
      .toArray();

    const pantry = pantryRows.map(formatPantryRow);
    const favSet = new Set(favIds);
    const docMap = new Map(recipeDocs.map((d) => [String(d._id), d]));

    const favoritos = favIds
      .map((id) => docMap.get(id))
      .filter(Boolean)
      .map((doc) => enrichRecipe(doc, pantry, favSet));

    return res.json({ favoritos });
  } catch (err) {
    console.error('GET /favorites (MongoDB caído):', err.message);
    return res.status(503).json({
      error: 'No se pueden mostrar las recetas favoritas porque MongoDB está fuera de servicio'
    });
  }
});

router.post('/:recetaId', async (req, res) => {
  try {
    const recetaId = String(req.params.recetaId || '').trim();
    if (!recetaId) {
      return res.status(400).json({ error: 'ID de receta requerido' });
    }

    await query(
      'INSERT IGNORE INTO favorites (user_id, recipe_id) VALUES (?, ?)',
      [req.user.id, recetaId]
    );
    return res.status(201).json({ ok: true });
  } catch (err) {
    console.error('POST /favorites/:recetaId error:', err);
    return res.status(503).json({ error: 'El servicio de favoritos (TiDB) no está disponible' });
  }
});

router.delete('/:recetaId', async (req, res) => {
  try {
    const recetaId = String(req.params.recetaId || '').trim();
    await query(
      'DELETE FROM favorites WHERE user_id = ? AND recipe_id = ?',
      [req.user.id, recetaId]
    );
    return res.json({ ok: true });
  } catch (err) {
    console.error('DELETE /favorites/:recetaId error:', err);
    return res.status(503).json({ error: 'El servicio de favoritos (TiDB) no está disponible' });
  }
});

module.exports = router;
