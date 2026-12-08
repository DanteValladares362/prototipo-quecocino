const dns = require('dns');
dns.setServers(['8.8.8.8', '1.1.1.1']);

require('dotenv').config();
const express = require('express');
const cors = require('cors');
const { query } = require('./db/tidb');
const { getMongoDb } = require('./db/mongo');

const authRoutes = require('./routes/auth');
const profileRoutes = require('./routes/profile');
const pantryRoutes = require('./routes/pantry');
const recipesRoutes = require('./routes/recipes');
const favoritesRoutes = require('./routes/favorites');
const notificationsRoutes = require('./routes/notifications');
const membershipRoutes = require('./routes/membership');
const backupsRoutes = require('./routes/backups');

process.on('uncaughtException', (err) => {
  console.error('[Servidor] Excepción no capturada (API sigue viva):', err.message);
});
process.on('unhandledRejection', (reason) => {
  console.error('[Servidor] Promesa rechazada (API sigue viva):', reason?.message || reason);
});

const app = express();
app.use(cors());
app.use(express.json({ limit: '4mb' }));

app.get('/health', async (_req, res) => {
  const status = { ok: true, tidb: 'down', mongodb: 'down' };
  try {
    await query('SELECT 1 AS ok');
    status.tidb = 'up';
  } catch (err) {
    status.ok = false;
    status.tidbError = err.message;
  }

  try {
    const db = await getMongoDb();
    await db.command({ ping: 1 });
    status.mongodb = 'up';
  } catch (err) {
    status.ok = false;
    status.mongoError = err.message;
  }

  res.status(status.ok ? 200 : 503).json(status);
});

app.use('/auth', authRoutes);
app.use('/profile', profileRoutes);
app.use('/pantry', pantryRoutes);
app.use('/recipes', recipesRoutes);
app.use('/favorites', favoritesRoutes);
app.use('/notifications', notificationsRoutes);
app.use('/membership', membershipRoutes);
app.use('/backups', backupsRoutes);

app.use((req, res) => {
  res.status(404).json({ error: `Ruta no encontrada: ${req.method} ${req.originalUrl}` });
});

const port = Number(process.env.PORT || 3000);
app.listen(port, '0.0.0.0', () => {
  console.log(`QueCocino API escuchando en http://0.0.0.0:${port}`);
});
