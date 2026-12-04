const fs = require('fs');
const mysql = require('mysql2/promise');

let pool = null;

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
    namedPlaceholders: false,
    dateStrings: true
  };

  if (withDatabase) {
    config.database = process.env.TIDB_DATABASE || 'quecocino';
    pool = mysql.createPool(config);
    return pool;
  }

  return mysql.createPool(config);
}

async function query(sql, params = []) {
  const [rows] = await getTidbPool().execute(sql, params);
  return rows;
}

module.exports = {
  getTidbPool,
  query
};
