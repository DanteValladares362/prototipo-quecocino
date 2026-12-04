const express = require('express');
const bcrypt = require('bcryptjs');
const { query, getTidbPool } = require('../db/tidb');
const { signToken } = require('../middleware/auth');

const router = express.Router();

router.post('/login', async (req, res) => {
  try {
    const correo = String(req.body?.correo || '').trim().toLowerCase();
    const password = String(req.body?.password || '');

    if (!correo || !password) {
      return res.status(400).json({ error: 'Ingresa tu correo y contraseña' });
    }

    const rows = await query(
      'SELECT id, nombre, correo, password_hash, plan FROM users WHERE LOWER(correo) = ? LIMIT 1',
      [correo]
    );
    if (rows.length === 0) {
      return res.status(401).json({ error: 'Correo o contraseña incorrectos' });
    }

    const user = rows[0];
    const ok = await bcrypt.compare(password, user.password_hash);
    if (!ok) {
      return res.status(401).json({ error: 'Correo o contraseña incorrectos' });
    }

    const token = signToken(user);
    return res.json({
      token,
      nombre: user.nombre,
      correo: user.correo,
      plan: user.plan || 'gratuito'
    });
  } catch (err) {
    console.error('POST /auth/login error:', err);
    return res.status(500).json({ error: 'Error al iniciar sesión' });
  }
});

router.post('/register', async (req, res) => {
  const conn = await getTidbPool().getConnection();
  try {
    const nombre = String(req.body?.nombre || '').trim();
    const correo = String(req.body?.correo || '').trim().toLowerCase();
    const password = String(req.body?.password || '');

    if (nombre.length < 2) {
      return res.status(400).json({ error: 'Ingresa tu nombre completo' });
    }
    if (!correo.includes('@')) {
      return res.status(400).json({ error: 'Ingresa un correo válido' });
    }
    if (password.length < 6) {
      return res.status(400).json({ error: 'La contraseña debe tener al menos 6 caracteres' });
    }

    const [existing] = await conn.execute(
      'SELECT id FROM users WHERE LOWER(correo) = ? LIMIT 1',
      [correo]
    );
    if (existing.length > 0) {
      return res.status(409).json({ error: 'Ese correo ya está registrado' });
    }

    const passwordHash = await bcrypt.hash(password, 10);

    await conn.beginTransaction();
    const [result] = await conn.execute(
      'INSERT INTO users (nombre, correo, password_hash, avatar_key, plan, estado_membresia) VALUES (?, ?, ?, ?, ?, ?)',
      [nombre, correo, passwordHash, 'avatar_1', 'gratuito', 'activa']
    );
    const userId = Number(result.insertId);

    await conn.execute(
      'INSERT INTO memberships (user_id, plan, estado, es_premium, renovacion_auto, escaneos_hoy, fecha_escaneos, limite_escaneos) VALUES (?, ?, ?, 0, 0, 0, CURRENT_DATE, 5)',
      [userId, 'gratuito', 'activa']
    );

    await conn.execute(
      'INSERT INTO notification_settings (user_id, caducidad_activa, dias_aviso, receta_dia_activa, hora_aviso, agotados_activa, recordatorio_escaner) VALUES (?, 1, 2, 1, ?, 1, 0)',
      [userId, '08:00']
    );

    await conn.execute(
      'INSERT INTO notifications (user_id, tipo, titulo, mensaje, accion_texto, accion_ruta, leida) VALUES (?, ?, ?, ?, ?, ?, 0)',
      [
        userId,
        'sistema',
        '¡Bienvenido a ¿Qué Cocino?!',
        'Escanea tu refrigerador o agrega ingredientes para descubrir recetas.',
        'Ver despensa',
        'despensa'
      ]
    );

    await conn.commit();

    const token = signToken({ id: userId, correo });
    return res.status(201).json({
      token,
      nombre,
      correo,
      plan: 'gratuito'
    });
  } catch (err) {
    await conn.rollback().catch(() => {});
    console.error('POST /auth/register error:', err);
    return res.status(500).json({ error: 'No se pudo crear la cuenta' });
  } finally {
    conn.release();
  }
});

router.post('/recover', async (req, res) => {
  try {
    const correo = String(req.body?.correo || '').trim().toLowerCase();
    if (!correo) {
      return res.status(400).json({ error: 'Ingresa tu correo electrónico' });
    }

    const rows = await query('SELECT id FROM users WHERE LOWER(correo) = ? LIMIT 1', [correo]);
    if (rows.length === 0) {
      return res.status(404).json({ error: 'No encontramos una cuenta con ese correo' });
    }

    const userId = Number(rows[0].id);
    const codigo = String(Math.floor(100000 + Math.random() * 900000));

    await query(
      'INSERT INTO password_resets (user_id, correo, codigo, expires_at, used) VALUES (?, ?, ?, NOW() + INTERVAL 15 MINUTE, 0)',
      [userId, correo, codigo]
    );

    return res.json({
      mensaje: 'Código de recuperación enviado a tu correo.',
      codigoDemo: codigo
    });
  } catch (err) {
    console.error('POST /auth/recover error:', err);
    return res.status(500).json({ error: 'Error al generar código de recuperación' });
  }
});

router.post('/reset-password', async (req, res) => {
  try {
    const correo = String(req.body?.correo || '').trim().toLowerCase();
    const codigo = String(req.body?.codigo || '').trim();
    const nuevaPassword = String(req.body?.nuevaPassword || '');

    if (!correo || !codigo || nuevaPassword.length < 6) {
      return res.status(400).json({ error: 'Datos inválidos para restablecer contraseña' });
    }

    const rows = await query(
      `SELECT id, user_id FROM password_resets
       WHERE LOWER(correo) = ? AND codigo = ? AND used = 0 AND expires_at > NOW()
       ORDER BY id DESC LIMIT 1`,
      [correo, codigo]
    );

    if (rows.length === 0) {
      return res.status(400).json({ error: 'Código inválido o expirado' });
    }

    const resetRow = rows[0];
    const hash = await bcrypt.hash(nuevaPassword, 10);

    await query('UPDATE users SET password_hash = ? WHERE id = ?', [hash, resetRow.user_id]);
    await query('UPDATE password_resets SET used = 1 WHERE id = ?', [resetRow.id]);

    return res.json({ mensaje: 'Contraseña restablecida correctamente' });
  } catch (err) {
    console.error('POST /auth/reset-password error:', err);
    return res.status(500).json({ error: 'No se pudo restablecer la contraseña' });
  }
});

module.exports = router;
