const express = require('express');
const { query } = require('../db/tidb');
const { requireAuth } = require('../middleware/auth');

const router = express.Router();
router.use(requireAuth);

router.get('/', async (req, res) => {
  try {
    const rows = await query(
      `SELECT id, tipo, titulo, mensaje, accion_texto, accion_ruta, leida, created_at
       FROM notifications
       WHERE user_id = ?
       ORDER BY created_at DESC, id DESC`,
      [req.user.id]
    );

    const notificaciones = rows.map((n) => ({
      id: Number(n.id),
      tipo: n.tipo || 'sistema',
      titulo: n.titulo,
      mensaje: n.mensaje,
      accionTexto: n.accion_texto || null,
      accionRuta: n.accion_ruta || null,
      leida: Boolean(n.leida),
      createdAt: n.created_at ? String(n.created_at).replace(' ', 'T') : ''
    }));

    const noLeidas = notificaciones.filter((n) => !n.leida).length;
    return res.json({ noLeidas, notificaciones });
  } catch (err) {
    console.error('GET /notifications error:', err);
    return res.status(500).json({ error: 'Error al obtener notificaciones' });
  }
});

router.post('/read-all', async (req, res) => {
  try {
    await query('UPDATE notifications SET leida = 1 WHERE user_id = ?', [req.user.id]);
    return res.json({ ok: true });
  } catch (err) {
    console.error('POST /notifications/read-all error:', err);
    return res.status(500).json({ error: 'No se pudieron marcar como leídas' });
  }
});

router.get('/settings', async (req, res) => {
  try {
    const rows = await query(
      'SELECT * FROM notification_settings WHERE user_id = ? LIMIT 1',
      [req.user.id]
    );
    if (rows.length === 0) {
      return res.json({
        caducidadActiva: true,
        diasAviso: 2,
        recetaDiaActiva: true,
        horaAviso: '08:00',
        agotadosActiva: true,
        recordatorioEscaner: false
      });
    }

    const s = rows[0];
    return res.json({
      caducidadActiva: Boolean(s.caducidad_activa),
      diasAviso: Number(s.dias_aviso || 2),
      recetaDiaActiva: Boolean(s.receta_dia_activa),
      horaAviso: s.hora_aviso || '08:00',
      agotadosActiva: Boolean(s.agotados_activa),
      recordatorioEscaner: Boolean(s.recordatorio_escaner)
    });
  } catch (err) {
    console.error('GET /notifications/settings error:', err);
    return res.status(500).json({ error: 'Error al obtener preferencias' });
  }
});

router.put('/settings', async (req, res) => {
  try {
    const caducidadActiva = req.body?.caducidadActiva !== false ? 1 : 0;
    const diasAviso = [1, 2, 3].includes(Number(req.body?.diasAviso)) ? Number(req.body.diasAviso) : 2;
    const recetaDiaActiva = req.body?.recetaDiaActiva !== false ? 1 : 0;
    const horaAviso = String(req.body?.horaAviso || '08:00').slice(0, 10);
    const agotadosActiva = req.body?.agotadosActiva !== false ? 1 : 0;
    const recordatorioEscaner = req.body?.recordatorioEscaner ? 1 : 0;

    await query(
      `INSERT INTO notification_settings (
        user_id, caducidad_activa, dias_aviso, receta_dia_activa, hora_aviso, agotados_activa, recordatorio_escaner
      ) VALUES (?, ?, ?, ?, ?, ?, ?)
      ON DUPLICATE KEY UPDATE
        caducidad_activa = VALUES(caducidad_activa),
        dias_aviso = VALUES(dias_aviso),
        receta_dia_activa = VALUES(receta_dia_activa),
        hora_aviso = VALUES(hora_aviso),
        agotados_activa = VALUES(agotados_activa),
        recordatorio_escaner = VALUES(recordatorio_escaner)`,
      [req.user.id, caducidadActiva, diasAviso, recetaDiaActiva, horaAviso, agotadosActiva, recordatorioEscaner]
    );

    return res.json({ ok: true });
  } catch (err) {
    console.error('PUT /notifications/settings error:', err);
    return res.status(500).json({ error: 'No se pudieron guardar las preferencias' });
  }
});

module.exports = router;
