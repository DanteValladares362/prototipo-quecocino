-- ============================================================================
-- ¿Qué Cocino? - Esquema Relacional para TiDB Cloud (MySQL-compatible, ACID)
-- Basado exactamente en las pantallas de Figma y el cliente Android (ApiClient.kt)
--
-- Datos en TiDB Cloud (transaccionales / relacionales):
--   - Usuarios, autenticación, recuperación de contraseña y perfil
--   - Despensa (ingredientes, cantidades, fechas de caducidad) y lista de compras
--   - Favoritos (referencia a recipe_id de MongoDB Atlas)
--   - Notificaciones y preferencias de notificación
--   - Membresías Premium y transacciones de pago (Tarjeta, Mercado Pago, OXXO)
--   - Respaldos y restauración (snapshot transaccional de Perfil + Despensa + Favoritos)
-- ============================================================================

CREATE DATABASE IF NOT EXISTS quecocino
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE quecocino;

-- 1. Usuarios y Perfil
CREATE TABLE IF NOT EXISTS users (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  nombre VARCHAR(120) NOT NULL,
  correo VARCHAR(180) NOT NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL,
  avatar_key VARCHAR(64) NOT NULL DEFAULT 'avatar_1',
  plan ENUM('gratuito', 'mensual', 'anual') NOT NULL DEFAULT 'gratuito',
  estado_membresia ENUM('activa', 'pendiente', 'cancelada', 'rechazada') NOT NULL DEFAULT 'activa',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. Códigos de recuperación de contraseña
CREATE TABLE IF NOT EXISTS password_resets (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  correo VARCHAR(180) NOT NULL,
  codigo VARCHAR(10) NOT NULL,
  expires_at DATETIME NOT NULL,
  used TINYINT(1) NOT NULL DEFAULT 0,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_password_resets_lookup (correo, codigo, used),
  CONSTRAINT fk_password_resets_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. Despensa del usuario (Ingredientes + Caducidad)
CREATE TABLE IF NOT EXISTS pantry_items (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  nombre VARCHAR(120) NOT NULL,
  cantidad INT NOT NULL DEFAULT 1,
  unidad VARCHAR(40) NOT NULL DEFAULT 'piezas',
  categoria ENUM('Verdura', 'Fruta', 'Lácteos', 'Carnes', 'Enlatados', 'Otros') NOT NULL DEFAULT 'Otros',
  caducidad DATE NULL,
  origen ENUM('manual', 'escaner') NOT NULL DEFAULT 'manual',
  imagen_key VARCHAR(64) NOT NULL DEFAULT 'ing_generico',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_pantry_user (user_id),
  INDEX idx_pantry_user_caducidad (user_id, caducidad),
  CONSTRAINT fk_pantry_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. Lista de compras (ingredientes faltantes agregados desde Detalle de Receta)
CREATE TABLE IF NOT EXISTS shopping_list (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  nombre VARCHAR(120) NOT NULL,
  cantidad VARCHAR(60) NOT NULL DEFAULT '1 pieza',
  comprado TINYINT(1) NOT NULL DEFAULT 0,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_shopping_user (user_id, comprado),
  CONSTRAINT fk_shopping_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. Recetas favoritas (guarda el ObjectId de MongoDB quecocino.recipes en TiDB Cloud)
CREATE TABLE IF NOT EXISTS favorites (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  recipe_id VARCHAR(48) NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uq_favorites_user_recipe (user_id, recipe_id),
  INDEX idx_favorites_user (user_id),
  CONSTRAINT fk_favorites_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. Notificaciones del usuario
CREATE TABLE IF NOT EXISTS notifications (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  tipo ENUM('caducidad', 'receta', 'respaldo', 'despensa', 'sistema') NOT NULL DEFAULT 'sistema',
  titulo VARCHAR(160) NOT NULL,
  mensaje VARCHAR(280) NOT NULL,
  accion_texto VARCHAR(60) NULL,
  accion_ruta VARCHAR(60) NULL,
  leida TINYINT(1) NOT NULL DEFAULT 0,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_notifications_user_read (user_id, leida, created_at),
  CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 7. Configuración / Ajustes de notificaciones
CREATE TABLE IF NOT EXISTS notification_settings (
  user_id BIGINT PRIMARY KEY,
  caducidad_activa TINYINT(1) NOT NULL DEFAULT 1,
  dias_aviso INT NOT NULL DEFAULT 2,
  receta_dia_activa TINYINT(1) NOT NULL DEFAULT 1,
  hora_aviso VARCHAR(10) NOT NULL DEFAULT '08:00',
  agotados_activa TINYINT(1) NOT NULL DEFAULT 1,
  recordatorio_escaner TINYINT(1) NOT NULL DEFAULT 0,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_notif_settings_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 8. Membresías (Gratuita y Premium Mensual / Anual)
CREATE TABLE IF NOT EXISTS memberships (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL UNIQUE,
  plan ENUM('gratuito', 'mensual', 'anual') NOT NULL DEFAULT 'gratuito',
  estado ENUM('activa', 'pendiente', 'cancelada', 'rechazada') NOT NULL DEFAULT 'activa',
  es_premium TINYINT(1) NOT NULL DEFAULT 0,
  metodo_pago ENUM('tarjeta_credito', 'tarjeta_debito', 'mercado_pago', 'oxxo') NULL,
  ultimos4 VARCHAR(4) NULL,
  fecha_activacion DATE NULL,
  proximo_cobro DATE NULL,
  renovacion_auto TINYINT(1) NOT NULL DEFAULT 0,
  escaneos_hoy INT NOT NULL DEFAULT 0,
  fecha_escaneos DATE NOT NULL DEFAULT (CURRENT_DATE),
  limite_escaneos INT NOT NULL DEFAULT 5,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_memberships_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 9. Historial de transacciones / pagos de membresía
CREATE TABLE IF NOT EXISTS payment_transactions (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  membership_id BIGINT NOT NULL,
  plan ENUM('mensual', 'anual') NOT NULL,
  metodo ENUM('tarjeta_credito', 'tarjeta_debito', 'mercado_pago', 'oxxo') NOT NULL,
  monto_mxn DECIMAL(10, 2) NOT NULL,
  referencia VARCHAR(64) NOT NULL,
  estado_pago ENUM('exitoso', 'pendiente', 'rechazado') NOT NULL DEFAULT 'exitoso',
  ultimos4 VARCHAR(4) NULL,
  fecha_limite DATETIME NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_payments_user (user_id, created_at),
  CONSTRAINT fk_payments_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  CONSTRAINT fk_payments_membership FOREIGN KEY (membership_id) REFERENCES memberships(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 10. Respaldos y restauración
CREATE TABLE IF NOT EXISTS backups (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  nombre_archivo VARCHAR(160) NOT NULL DEFAULT 'que-cocino_respaldo.json',
  tamano_mb DECIMAL(6, 2) NOT NULL DEFAULT 2.40,
  estado VARCHAR(40) NOT NULL DEFAULT 'Completado',
  snapshot_json JSON NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_backups_user (user_id, created_at),
  CONSTRAINT fk_backups_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
