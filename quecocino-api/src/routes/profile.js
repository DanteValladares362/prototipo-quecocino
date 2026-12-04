const express = require('express');
const bcrypt = require('bcryptjs');
const { query } = require('../db/tidb');
const { requireAuth } = require('../middleware/auth');

const router = express.Router();
router.use(requireAuth);

router.get('/', async (req, res) => {
  try {
    const users = await query(
      'SELECT id, nombre, correo, avatar_key, plan, estado_membresia FROM users WHERE id = ? LIMIT 1',
      [req.user.id]
    );
    if (users.length === 0) {
      return res.status(404).json({ error: 'Usuario no encontrado' });
    }

    const unreadRows = await query(
      'SELECT COUNT(*) AS total FROM notifications WHERE user_id = ? AND leida = 0',
      [req.user.id]
    );

    const u = users[0];
    return res.json({
      id: Number(u.id),
      nombre: u.nombre,
      correo: u.correo,
      avatarKey: u.avatar_key || 'avatar_1',
      plan: u.plan || 'gratuito',
      estadoMembresia: u.estado_membresia || 'activa',
      notificacionesNoLeidas: Number(unreadRows[0]?.total || 0)
    });
  } catch (err) {
    console.error('GET /profile error:', err);
    return res.status(500).json({ error: 'Error al obtener perfil' });
  }
});

router.patch('/', async (req, res) => {
  try {
    const nombre = String(req.body?.nombre || '').trim();
    const correo = String(req.body?.correo || '').trim().toLowerCase();

    if (nombre.length < 2 || !correo.includes('@')) {
      return res.status(400).json({ error: 'Nombre o correo inválido' });
    }

    const dup = await query(
      'SELECT id FROM users WHERE LOWER(correo) = ? AND id <> ? LIMIT 1',
      [correo, req.user.id]
    );
    if (dup.length > 0) {
      return res.status(409).json({ error: 'Ese correo ya pertenece a otra cuenta' });
    }

    await query('UPDATE users SET nombre = ?, correo = ? WHERE id = ?', [nombre, correo, req.user.id]);

    const updated = await query(
      'SELECT id, nombre, correo, avatar_key FROM users WHERE id = ? LIMIT 1',
      [req.user.id]
    );
    const u = updated[0];

    return res.json({
      id: Number(u.id),
      nombre: u.nombre,
      correo: u.correo,
      avatarKey: u.avatar_key || 'avatar_1'
    });
  } catch (err) {
    console.error('PATCH /profile error:', err);
    return res.status(500).json({ error: 'Error al actualizar datos' });
  }
});

router.put('/password', async (req, res) => {
  try {
    const passwordActual = String(req.body?.passwordActual || '');
    const passwordNueva = String(req.body?.passwordNueva || '');

    if (!passwordActual || passwordNueva.length < 6) {
      return res.status(400).json({ error: 'La nueva contraseña debe tener al menos 6 caracteres' });
    }

    const rows = await query('SELECT password_hash FROM users WHERE id = ? LIMIT 1', [req.user.id]);
    if (rows.length === 0) {
      return res.status(404).json({ error: 'Usuario no encontrado' });
    }

    const ok = await bcrypt.compare(passwordActual, rows[0].password_hash);
    if (!ok) {
      return res.status(401).json({ error: 'La contraseña actual es incorrecta' });
    }

    const newHash = await bcrypt.hash(passwordNueva, 10);
    await query('UPDATE users SET password_hash = ? WHERE id = ?', [newHash, req.user.id]);

    return res.json({ mensaje: 'Contraseña actualizada correctamente' });
  } catch (err) {
    console.error('PUT /profile/password error:', err);
    return res.status(500).json({ error: 'Error al cambiar la contraseña' });
  }
});

module.exports = router;
