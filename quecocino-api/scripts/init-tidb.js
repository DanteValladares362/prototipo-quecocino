require('dotenv').config();
const fs = require('fs');
const path = require('path');
const bcrypt = require('bcryptjs');
const { getTidbPool } = require('../src/db/tidb');

function assertEnv() {
  const required = ['TIDB_HOST', 'TIDB_USER', 'TIDB_PASSWORD'];
  for (const key of required) {
    const val = (process.env[key] || '').trim();
    if (!val || val.includes('tu_usuario') || val.includes('tu_password')) {
      throw new Error(`Falta configurar ${key} en el archivo .env`);
    }
  }
}

async function runSqlFile(conn, filePath, replacements = {}) {
  let sql = fs.readFileSync(filePath, 'utf8');
  for (const [key, value] of Object.entries(replacements)) {
    sql = sql.split(key).join(value);
  }

  const cleaned = sql
    .split(/\r?\n/)
    .filter((line) => !line.trim().startsWith('--'))
    .join('\n');

  const statements = cleaned
    .split(/;\s*(?:\r?\n|$)/)
    .map((s) => s.trim())
    .filter(Boolean);

  for (const stmt of statements) {
    await conn.query(stmt);
  }
}

async function main() {
  assertEnv();
  const pool = getTidbPool(false);
  const conn = await pool.getConnection();
  try {
    console.log('Conectado a TiDB Cloud. Creando esquema...');
    await runSqlFile(conn, path.join(__dirname, '..', 'sql', 'schema_tidb.sql'));

    const realHash = await bcrypt.hash('QueCocino2026!', 10);
    console.log('Insertando datos iniciales de Figma en TiDB Cloud...');
    await runSqlFile(conn, path.join(__dirname, '..', 'sql', 'seed_tidb.sql'), {
      '$2a$10$cGqzMu.sC6rLJMYZxnm6fu/u9FIzmh8dVQk.Y5HX7BIn0b0nhDpnG': realHash
    });

    console.log('TiDB Cloud inicializado correctamente.');
  } finally {
    conn.release();
    await pool.end();
  }
}

main().catch((err) => {
  console.error('Error al inicializar TiDB Cloud:', err.message || err);
  process.exit(1);
});
