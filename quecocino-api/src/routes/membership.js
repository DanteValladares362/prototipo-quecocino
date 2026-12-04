const express = require('express');
const { query, getTidbPool } = require('../db/tidb');
const { requireAuth } = require('../middleware/auth');
const { formatMembershipRow } = require('../utils/helpers');

const router = express.Router();
router.use(requireAuth);

const VALID_PLANS = new Set(['mensual', 'anual']);
const VALID_METHODS = new Set(['tarjeta_credito', 'tarjeta_debito', 'mercado_pago', 'oxxo']);

async function ensureMembershipRow(conn, userId) {
  const [rows] = await conn.execute('SELECT * FROM memberships WHERE user_id = ? LIMIT 1', [userId]);
  if (rows.length > 0) return rows[0];

  await conn.execute(
    'INSERT INTO memberships (user_id, plan, estado, es_premium, renovacion_auto, escaneos_hoy, fecha_escaneos, limite_escaneos) VALUES (?, ?, ?, 0, 0, 0, CURRENT_DATE, 5)',
    [userId, 'gratuito', 'activa']
  );
  const [created] = await conn.execute('SELECT * FROM memberships WHERE user_id = ? LIMIT 1', [userId]);
  return created[0];
}

router.get('/', async (req, res) => {
  const conn = await getTidbPool().getConnection();
  try {
    const row = await ensureMembershipRow(conn, req.user.id);
    return res.json({ membresia: formatMembershipRow(row) });
  } catch (err) {
    console.error('GET /membership error:', err);
    return res.status(500).json({ error: 'Error al consultar la membresía' });
  } finally {
    conn.release();
  }
});

router.post('/subscribe', async (req, res) => {
  const plan = VALID_PLANS.has(req.body?.plan) ? req.body.plan : 'anual';
  const metodo = VALID_METHODS.has(req.body?.metodo) ? req.body.metodo : 'tarjeta_credito';
  const ultimos4 = req.body?.ultimos4 ? String(req.body.ultimos4).replace(/\D/g, '').slice(-4) : null;
  const montoMxn = plan === 'anual' ? 499.0 : 69.0;

  const conn = await getTidbPool().getConnection();
  try {
    await conn.beginTransaction();
    const membership = await ensureMembershipRow(conn, req.user.id);

    const isOxxo = metodo === 'oxxo';
    const estadoPago = isOxxo ? 'pendiente' : 'exitoso';
    const rand = String(Math.floor(10000000 + Math.random() * 89999999));
    const referencia = isOxxo ? `9301 4587 ${rand.slice(0, 4)} ${rand.slice(4)}` : `TRX-2026-${rand}`;
    const intervalSql = plan === 'anual' ? 'INTERVAL 1 YEAR' : 'INTERVAL 1 MONTH';

    await conn.execute(
      `INSERT INTO payment_transactions (
        user_id, membership_id, plan, metodo, monto_mxn, referencia, estado_pago, ultimos4, fecha_limite
      ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ${isOxxo ? 'NOW() + INTERVAL 1 DAY' : 'NULL'})`,
      [req.user.id, membership.id, plan, metodo, montoMxn, referencia, estadoPago, ultimos4]
    );

    if (isOxxo) {
      await conn.execute(
        `UPDATE memberships
         SET plan = ?, estado = 'pendiente', metodo_pago = 'oxxo', ultimos4 = NULL
         WHERE user_id = ?`,
        [plan, req.user.id]
      );
      await conn.execute(
        `UPDATE users SET estado_membresia = 'pendiente' WHERE id = ?`,
        [req.user.id]
      );
    } else {
      await conn.execute(
        `UPDATE memberships
         SET plan = ?,
             estado = 'activa',
             es_premium = 1,
             metodo_pago = ?,
             ultimos4 = ?,
             fecha_activacion = CURRENT_DATE,
             proximo_cobro = DATE_ADD(CURRENT_DATE, ${intervalSql}),
             renovacion_auto = 1,
             limite_escaneos = 30
         WHERE user_id = ?`,
        [plan, metodo, ultimos4, req.user.id]
      );
      await conn.execute(
        `UPDATE users SET plan = ?, estado_membresia = 'activa' WHERE id = ?`,
        [plan, req.user.id]
      );
    }

    const [updated] = await conn.execute('SELECT * FROM memberships WHERE user_id = ? LIMIT 1', [req.user.id]);
    await conn.commit();

    return res.json({
      estadoPago,
      referencia,
      montoMxn,
      membresia: formatMembershipRow(updated[0])
    });
  } catch (err) {
    await conn.rollback().catch(() => {});
    console.error('POST /membership/subscribe error:', err);
    return res.status(500).json({ error: 'Error al procesar la suscripción' });
  } finally {
    conn.release();
  }
});

router.post('/confirm-oxxo', async (req, res) => {
  const conn = await getTidbPool().getConnection();
  try {
    await conn.beginTransaction();
    const membership = await ensureMembershipRow(conn, req.user.id);
    const plan = membership.plan === 'mensual' ? 'mensual' : 'anual';
    const intervalSql = plan === 'anual' ? 'INTERVAL 1 YEAR' : 'INTERVAL 1 MONTH';

    await conn.execute(
      `UPDATE payment_transactions
       SET estado_pago = 'exitoso'
       WHERE user_id = ? AND metodo = 'oxxo' AND estado_pago = 'pendiente'`,
      [req.user.id]
    );

    await conn.execute(
      `UPDATE memberships
       SET plan = ?,
           estado = 'activa',
           es_premium = 1,
           metodo_pago = 'oxxo',
           fecha_activacion = CURRENT_DATE,
           proximo_cobro = DATE_ADD(CURRENT_DATE, ${intervalSql}),
           renovacion_auto = 1,
           limite_escaneos = 30
       WHERE user_id = ?`,
      [plan, req.user.id]
    );

    await conn.execute(
      `UPDATE users SET plan = ?, estado_membresia = 'activa' WHERE id = ?`,
      [plan, req.user.id]
    );

    const [updated] = await conn.execute('SELECT * FROM memberships WHERE user_id = ? LIMIT 1', [req.user.id]);
    await conn.commit();

    return res.json({ membresia: formatMembershipRow(updated[0]) });
  } catch (err) {
    await conn.rollback().catch(() => {});
    console.error('POST /membership/confirm-oxxo error:', err);
    return res.status(500).json({ error: 'No se pudo confirmar el pago OXXO' });
  } finally {
    conn.release();
  }
});

router.post('/cancel', async (req, res) => {
  try {
    await query('UPDATE memberships SET renovacion_auto = 0 WHERE user_id = ?', [req.user.id]);
    const rows = await query('SELECT * FROM memberships WHERE user_id = ? LIMIT 1', [req.user.id]);
    if (rows.length === 0) {
      return res.status(404).json({ error: 'Membresía no encontrada' });
    }
    return res.json({ membresia: formatMembershipRow(rows[0]) });
  } catch (err) {
    console.error('POST /membership/cancel error:', err);
    return res.status(500).json({ error: 'Error al cancelar la renovación' });
  }
});

module.exports = router;
