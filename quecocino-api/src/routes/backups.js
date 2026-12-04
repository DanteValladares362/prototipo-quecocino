const express = require('express');
const { query, getTidbPool } = require('../db/tidb');
const { requireAuth } = require('../middleware/auth');
const { formatDateOnly } = require('../utils/helpers');

const router = express.Router();
router.use(requireAuth);

function formatBackupRow(row) {
  return {
    id: Number(row.id),
    nombreArchivo: row.nombre_archivo || 'que-cocino_respaldo.json',
    estado: row.estado || 'Completado',
    createdAt: row.created_at ? String(row.created_at).replace(' ', 'T') : ''
  };
}

router.get('/', async (req, res) => {
  try {
    const rows = await query(
      'SELECT id, nombre_archivo, estado, created_at FROM backups WHERE user_id = ? ORDER BY created_at DESC, id DESC',
      [req.user.id]
    );
    const respaldos = rows.map(formatBackupRow);
    return res.json({
      ultimo: respaldos[0] || null,
      respaldos
    });
  } catch (err) {
    console.error('GET /backups error:', err);
    return res.status(500).json({ error: 'Error al obtener respaldos' });
  }
});

router.post('/', async (req, res) => {
  const conn = await getTidbPool().getConnection();
  try {
    const [users] = await conn.execute(
      'SELECT nombre, correo, avatar_key FROM users WHERE id = ? LIMIT 1',
      [req.user.id]
    );
    const [pantry] = await conn.execute(
      'SELECT nombre, cantidad, unidad, categoria, caducidad, origen, imagen_key FROM pantry_items WHERE user_id = ?',
      [req.user.id]
    );
    const [favs] = await conn.execute(
      'SELECT recipe_id FROM favorites WHERE user_id = ?',
      [req.user.id]
    );

    const snapshot = {
      perfil: users[0]
        ? { nombre: users[0].nombre, correo: users[0].correo, avatarKey: users[0].avatar_key }
        : {},
      despensa: pantry.map((p) => ({
        nombre: p.nombre,
        cantidad: Number(p.cantidad),
        unidad: p.unidad,
        categoria: p.categoria,
        caducidad: formatDateOnly(p.caducidad),
        origen: p.origen,
        imagenKey: p.imagen_key
      })),
      favoritos: favs.map((f) => String(f.recipe_id))
    };

    const jsonStr = JSON.stringify(snapshot);
    const tamanoMb = Math.max(0.1, Number((Buffer.byteLength(jsonStr, 'utf8') / (1024 * 1024)).toFixed(2)));
    const nombreArchivo = `que-cocino_respaldo_${new Date().toISOString().slice(0, 10)}.json`;

    await conn.beginTransaction();
    const [result] = await conn.execute(
      'INSERT INTO backups (user_id, archivo, nombre_archivo, tamano_bytes, tamano_mb, estado, snapshot_json) VALUES (?, ?, ?, ?, ?, ?, ?)',
      [req.user.id, nombreArchivo, nombreArchivo, Buffer.byteLength(jsonStr, 'utf8'), tamanoMb, 'Completado', jsonStr]
    );

    await conn.execute(
      'INSERT INTO notifications (user_id, tipo, titulo, mensaje, leida) VALUES (?, ?, ?, ?, 0)',
      [req.user.id, 'respaldo', 'Respaldo completado', 'Tu despensa y favoritos están a salvo.']
    );

    const [created] = await conn.execute(
      'SELECT id, nombre_archivo, estado, created_at FROM backups WHERE id = ? LIMIT 1',
      [result.insertId]
    );
    await conn.commit();

    return res.status(201).json({
      ...formatBackupRow(created[0]),
      snapshot
    });
  } catch (err) {
    await conn.rollback().catch(() => {});
    console.error('POST /backups error:', err);
    return res.status(500).json({ error: 'No se pudo crear el respaldo' });
  } finally {
    conn.release();
  }
});

router.post('/restore', async (req, res) => {
  const conn = await getTidbPool().getConnection();
  try {
    let snapshot = req.body?.snapshot || null;
    if (typeof snapshot === 'string') {
      snapshot = JSON.parse(snapshot);
    }

    if (!snapshot) {
      const backupId = req.body?.backupId ? Number(req.body.backupId) : null;
      const sql = backupId
        ? 'SELECT id, snapshot_json FROM backups WHERE id = ? AND user_id = ? LIMIT 1'
        : 'SELECT id, snapshot_json FROM backups WHERE user_id = ? ORDER BY created_at DESC, id DESC LIMIT 1';
      const params = backupId ? [backupId, req.user.id] : [req.user.id];

      const [rows] = await conn.execute(sql, params);
      if (rows.length === 0) {
        return res.status(404).json({ error: 'No se encontró un respaldo para restaurar' });
      }
      const rawSnapshot = rows[0].snapshot_json;
      snapshot = typeof rawSnapshot === 'string' ? JSON.parse(rawSnapshot) : rawSnapshot;
    }

    const despensa = Array.isArray(snapshot?.despensa) ? snapshot.despensa : [];
    const favoritos = Array.isArray(snapshot?.favoritos) ? snapshot.favoritos : [];

    await conn.beginTransaction();

    if (snapshot?.perfil?.nombre) {
      await conn.execute('UPDATE users SET nombre = ? WHERE id = ?', [
        snapshot.perfil.nombre,
        req.user.id
      ]);
    }

    await conn.execute('DELETE FROM pantry_items WHERE user_id = ?', [req.user.id]);
    for (const item of despensa) {
      await conn.execute(
        `INSERT INTO pantry_items (user_id, nombre, cantidad, unidad, categoria, caducidad, origen, imagen_key)
         VALUES (?, ?, ?, ?, ?, ?, ?, ?)`,
        [
          req.user.id,
          item.nombre,
          Math.max(1, Number(item.cantidad || 1)),
          item.unidad || 'piezas',
          item.categoria || 'Otros',
          item.caducidad ? formatDateOnly(item.caducidad) : null,
          item.origen === 'escaner' ? 'escaner' : 'manual',
          item.imagenKey || 'ing_generico'
        ]
      );
    }

    await conn.execute('DELETE FROM favorites WHERE user_id = ?', [req.user.id]);
    for (const recipeId of favoritos) {
      await conn.execute(
        'INSERT IGNORE INTO favorites (user_id, recipe_id) VALUES (?, ?)',
        [req.user.id, String(recipeId)]
      );
    }

    await conn.commit();

    return res.json({
      ingredientesRestaurados: despensa.length,
      favoritosRestaurados: favoritos.length
    });
  } catch (err) {
    await conn.rollback().catch(() => {});
    console.error('POST /backups/restore error:', err);
    return res.status(500).json({ error: 'Error al restaurar el respaldo' });
  } finally {
    conn.release();
  }
});

module.exports = router;

