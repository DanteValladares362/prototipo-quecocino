const { MongoClient } = require('mongodb');

let client = null;
let db = null;
let mongoDownUntil = 0;
const COOLDOWN_MS = 4000;

function withTimeout(promise, ms) {
  return Promise.race([
    promise,
    new Promise((_, reject) =>
      setTimeout(() => reject(new Error('MongoDB timeout rápido')), ms)
    )
  ]);
}

async function getMongoDb() {
  if (Date.now() < mongoDownUntil) {
    throw new Error('MongoDB no disponible (respuesta rápida)');
  }

  const uri = process.env.MONGODB_URI;
  if (!uri) {
    throw new Error('Falta MONGODB_URI en .env');
  }

  try {
    if (!client || !db) {
      const c = new MongoClient(uri, {
        serverSelectionTimeoutMS: 8000,
        connectTimeoutMS: 8000,
        socketTimeoutMS: 1500,
        maxPoolSize: 10
      });
      await withTimeout(c.connect(), 8000);
      client = c;
      db = client.db(process.env.MONGODB_DATABASE || 'quecocino');
    } else {
      // Verifica en max 1.2s que el socket activo responda
      await withTimeout(db.command({ ping: 1 }), 1200);
    }
    mongoDownUntil = 0;
    return db;
  } catch (err) {
    mongoDownUntil = Date.now() + COOLDOWN_MS;
    if (client) {
      client.close().catch(() => {});
      client = null;
      db = null;
    }
    throw err;
  }
}

async function closeMongo() {
  if (client) {
    await client.close();
    client = null;
    db = null;
  }
}

module.exports = {
  getMongoDb,
  closeMongo
};

