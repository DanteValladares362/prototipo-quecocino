const fs = require('fs');
const mysql = require('mysql2/promise');

let pool = null;
let tidbDownUntil = 0; // Timestamp hasta el cual asumimos TiDB caído (evita esperas repetidas)
const COOLDOWN_MS = 4000; // Reintenta conexión real cada 4 segundos

function buildSslConfig() {
  const caPath = process.env.TIDB_CA_PATH;
  if (caPath && fs.existsSync(caPath)) {
    return {
      minVersion: 'TLSv1.2',
      ca: fs.readFileSync(caPath, 'utf8'),
      rejectUnauthorized: true
    };
  }
  return {
    minVersion: 'TLSv1.2',
    rejectUnauthorized: true
  };
}

function getTidbPool(withDatabase = true) {
  if (withDatabase && pool) return pool;

  const config = {
    host: process.env.TIDB_HOST,
    port: Number(process.env.TIDB_PORT || 4000),
    user: process.env.TIDB_USER,
    password: process.env.TIDB_PASSWORD,
    ssl: buildSslConfig(),
    waitForConnections: true,
    connectionLimit: 10,
    connectTimeout: 1200,
    enableKeepAlive: true,
    keepAliveInitialDelay: 10000,
    namedPlaceholders: false,
    dateStrings: true
  };

  if (withDatabase) {
    config.database = process.env.TIDB_DATABASE || 'quecocino';
    pool = mysql.createPool(config);
    pool.on('error', (err) => {
      tidbDownUntil = Date.now() + COOLDOWN_MS;
      console.warn('[TiDB Pool] Error capturado:', err.message);
    });
    return pool;
  }

  const tempPool = mysql.createPool(config);
  tempPool.on('error', () => {});
  return tempPool;
}

function withTimeout(promise, ms) {
  return Promise.race([
    promise,
    new Promise((_, reject) =>
      setTimeout(() => reject(new Error('TiDB timeout rápido')), ms)
    )
  ]);
}

async function query(sql, params = []) {
  if (Date.now() < tidbDownUntil) {
    throw new Error('TiDB no disponible (respuesta rápida)');
  }
  try {
    const [rows] = await withTimeout(getTidbPool().execute(sql, params), 1500);
    tidbDownUntil = 0;
    return rows;
  } catch (err) {
    tidbDownUntil = Date.now() + COOLDOWN_MS;
    throw err;
  }
}

module.exports = {
  getTidbPool,
  query
};
