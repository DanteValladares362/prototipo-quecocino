const jwt = require('jsonwebtoken');

function getJwtSecret() {
  return process.env.JWT_SECRET || 'quecocino_dev_secret_change_me';
}

function signToken(user) {
  return jwt.sign(
    { id: user.id, correo: user.correo },
    getJwtSecret(),
    { expiresIn: '30d' }
  );
}

function requireAuth(req, res, next) {
  const header = req.headers.authorization || '';
  const token = header.startsWith('Bearer ') ? header.slice(7).trim() : '';
  if (!token) {
    return res.status(401).json({ error: 'Token requerido' });
  }
  try {
    const payload = jwt.verify(token, getJwtSecret());
    req.user = { id: Number(payload.id), correo: payload.correo };
    return next();
  } catch {
    return res.status(401).json({ error: 'Sesión expirada o token inválido' });
  }
}

module.exports = {
  signToken,
  requireAuth
};
