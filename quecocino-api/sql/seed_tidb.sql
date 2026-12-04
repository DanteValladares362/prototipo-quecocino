-- ============================================================================
-- ¿Qué Cocino? - Datos Iniciales (Seed) para TiDB Cloud
-- Exactamente conforme a las pantallas de Figma:
--   - Usuario: María Osuna (maria.osuna@gmail.com) | Plan: Premium Anual
--   - Contraseña demo: QueCocino2026! (hash bcrypt)
--   - Despensa: Tomate (3), Zanahoria (2), Lechuga (1), Brócoli (2),
--     Maíz / Elote (3), Pepino (5), Huevo (6), Queso (1), Leche (1), Atún (2), Pasta (500 g)
--   - Favoritos (6 recetas en MongoDB): Ensalada César, Tacos de pollo, Pasta Alfredo,
--     Salpicón de Atún, Sopa de lentejas, Camarones Roca
--   - Notificaciones: 3 sin leer + 2 leídas de ayer (exactas de Figma)
--   - Membresía Premium Anual ($499 MXN) + Transacción TRX-2026-48291736
--   - Respaldo inicial: que-cocino_respaldo.json (2.4 MB)
-- ============================================================================

USE quecocino;

-- 1. Usuario principal de Figma: María Osuna
-- Password en texto plano para pruebas: QueCocino2026!
INSERT INTO users (id, nombre, correo, password_hash, avatar_key, plan, estado_membresia)
VALUES (
  1,
  'María Osuna',
  'maria.osuna@gmail.com',
  '$2a$10$cGqzMu.sC6rLJMYZxnm6fu/u9FIzmh8dVQk.Y5HX7BIn0b0nhDpnG',
  'avatar_1',
  'anual',
  'activa'
)
ON DUPLICATE KEY UPDATE
  nombre = VALUES(nombre),
  avatar_key = VALUES(avatar_key),
  plan = VALUES(plan),
  estado_membresia = VALUES(estado_membresia);

-- 2. Despensa exacta de Figma (Home, Despensa-ingredientes, Despensa-caducar y Detalle de receta)
DELETE FROM pantry_items WHERE user_id = 1;

INSERT INTO pantry_items (user_id, nombre, cantidad, unidad, categoria, caducidad, origen, imagen_key)
VALUES
  (1, 'Tomate',       3,   'piezas', 'Verdura',   DATE_ADD(CURRENT_DATE, INTERVAL 6 DAY),  'manual',  'ing_tomate'),
  (1, 'Zanahoria',    2,   'piezas', 'Verdura',   DATE_ADD(CURRENT_DATE, INTERVAL 3 DAY),  'manual',  'ing_zanahoria'),
  (1, 'Lechuga',      1,   'pieza',  'Verdura',   DATE_ADD(CURRENT_DATE, INTERVAL 5 DAY),  'escaner', 'ing_lechuga'),
  (1, 'Brócoli',      2,   'piezas', 'Verdura',   DATE_ADD(CURRENT_DATE, INTERVAL 2 DAY),  'manual',  'ing_brocoli'),
  (1, 'Maíz / Elote', 3,   'piezas', 'Verdura',   DATE_ADD(CURRENT_DATE, INTERVAL 7 DAY),  'manual',  'ing_elote'),
  (1, 'Pepino',       5,   'piezas', 'Verdura',   DATE_ADD(CURRENT_DATE, INTERVAL 6 DAY),  'manual',  'ing_pepino'),
  (1, 'Huevo',        6,   'piezas', 'Otros',     DATE_ADD(CURRENT_DATE, INTERVAL 10 DAY), 'escaner', 'ing_generico'),
  (1, 'Queso',        1,   'pieza',  'Lácteos',   DATE_ADD(CURRENT_DATE, INTERVAL 2 DAY),  'escaner', 'ing_generico'),
  (1, 'Leche',        1,   'litro',  'Lácteos',   DATE_ADD(CURRENT_DATE, INTERVAL 2 DAY),  'manual',  'ing_generico'),
  (1, 'Atún',         2,   'latas',  'Enlatados', DATE_ADD(CURRENT_DATE, INTERVAL 1 DAY),  'manual',  'ing_generico'),
  (1, 'Pasta',        500, 'g',      'Otros',     DATE_ADD(CURRENT_DATE, INTERVAL 90 DAY), 'manual',  'ing_generico');

-- 3. Lista de compras (ejemplo con Queso parmesano faltante en Pasta con verduras)
DELETE FROM shopping_list WHERE user_id = 1;
INSERT INTO shopping_list (user_id, nombre, cantidad, comprado)
VALUES
  (1, 'Queso parmesano', '30 g', 0);

-- 4. Favoritos exactos de Figma pantalla "Mis favoritos" (IDs reales de MongoDB quecocino.recipes)
DELETE FROM favorites WHERE user_id = 1;
INSERT INTO favorites (user_id, recipe_id)
VALUES
  (1, '6b122587d10d91d6dd6a4443'), -- Ensalada César
  (1, '6b122587d10d91d6dd6a4446'), -- Tacos de pollo
  (1, '6b122587d10d91d6dd6a4447'), -- Pasta Alfredo
  (1, '6b122587d10d91d6dd6a4448'), -- Salpicón de Atún
  (1, '6b122587d10d91d6dd6a4449'), -- Sopa de lentejas
  (1, '6b122587d10d91d6dd6a4445'); -- Camarones Roca

-- 5. Notificaciones exactas de Figma pantalla "Notificaciones" (3 no leídas + 2 leídas)
DELETE FROM notifications WHERE user_id = 1;
INSERT INTO notifications (user_id, tipo, titulo, mensaje, accion_texto, accion_ruta, leida, created_at)
VALUES
  (1, 'caducidad', 'Tu leche caduca mañana',           'Úsala hoy en un arroz con leche o licuado.',  'Ver recetas',  'recetas',          0, NOW() - INTERVAL 10 MINUTE),
  (1, 'caducidad', '3 productos caducan esta semana',  'Atún, zanahorias y brócoli. ¡Aprovéchalos!',   'Ver despensa', 'despensa_caducar', 0, NOW() - INTERVAL 1 HOUR),
  (1, 'receta',    'Receta del día: Pasta con verduras','Lista en 20 min con lo que ya tienes.',       'Cocinar',      'recetas',          0, NOW() - INTERVAL 3 HOUR),
  (1, 'despensa',  'Se te acabaron los huevos',        'Agrégalos a tu lista para el súper.',          NULL,           NULL,               1, NOW() - INTERVAL 1 DAY),
  (1, 'respaldo',  'Respaldo completado',              'Tu despensa y favoritos están a salvo.',       NULL,           NULL,               1, NOW() - INTERVAL 1 DAY);

-- 6. Ajustes de notificaciones exactos de Figma pantalla "Ajustes de notificaciones"
INSERT INTO notification_settings (
  user_id, caducidad_activa, dias_aviso, receta_dia_activa, hora_aviso, agotados_activa, recordatorio_escaner
)
VALUES (1, 1, 2, 1, '08:00', 1, 0)
ON DUPLICATE KEY UPDATE
  caducidad_activa = VALUES(caducidad_activa),
  dias_aviso = VALUES(dias_aviso),
  receta_dia_activa = VALUES(receta_dia_activa),
  hora_aviso = VALUES(hora_aviso),
  agotados_activa = VALUES(agotados_activa),
  recordatorio_escaner = VALUES(recordatorio_escaner);

-- 7. Membresía Premium Anual exacta de Figma pantalla "11. Mi membresía"
INSERT INTO memberships (
  id, user_id, plan, estado, es_premium, metodo_pago, ultimos4,
  fecha_activacion, proximo_cobro, renovacion_auto, escaneos_hoy, fecha_escaneos, limite_escaneos
)
VALUES (
  1, 1, 'anual', 'activa', 1, 'tarjeta_credito', '4242',
  '2026-12-01', '2027-12-01', 1, 4, CURRENT_DATE, 30
)
ON DUPLICATE KEY UPDATE
  plan = VALUES(plan),
  estado = VALUES(estado),
  es_premium = VALUES(es_premium),
  metodo_pago = VALUES(metodo_pago),
  ultimos4 = VALUES(ultimos4),
  fecha_activacion = VALUES(fecha_activacion),
  proximo_cobro = VALUES(proximo_cobro),
  renovacion_auto = VALUES(renovacion_auto),
  escaneos_hoy = VALUES(escaneos_hoy),
  fecha_escaneos = VALUES(fecha_escaneos),
  limite_escaneos = VALUES(limite_escaneos);

-- 8. Transacción de pago de Figma pantalla "9. Pago exitoso"
DELETE FROM payment_transactions WHERE user_id = 1;
INSERT INTO payment_transactions (
  user_id, membership_id, plan, metodo, monto_mxn, referencia, estado_pago, ultimos4, created_at
)
VALUES (
  1, 1, 'anual', 'tarjeta_credito', 499.00, 'TRX-2026-48291736', 'exitoso', '4242', '2026-12-01 10:00:00'
);

-- 9. Respaldo inicial exacto de Figma pantallas "Respaldos y restauración" y "Respaldo creado"
DELETE FROM backups WHERE user_id = 1;
INSERT INTO backups (user_id, nombre_archivo, tamano_mb, estado, snapshot_json, created_at)
VALUES (
  1,
  'que-cocino_respaldo.json',
  2.40,
  'Completado',
  JSON_OBJECT(
    'perfil', JSON_OBJECT(
      'nombre', 'María Osuna',
      'correo', 'maria.osuna@gmail.com',
      'avatarKey', 'avatar_1'
    ),
    'despensa', JSON_ARRAY(
      JSON_OBJECT('nombre', 'Tomate',       'cantidad', 3,   'unidad', 'piezas', 'categoria', 'Verdura',   'origen', 'manual',  'imagenKey', 'ing_tomate'),
      JSON_OBJECT('nombre', 'Zanahoria',    'cantidad', 2,   'unidad', 'piezas', 'categoria', 'Verdura',   'origen', 'manual',  'imagenKey', 'ing_zanahoria'),
      JSON_OBJECT('nombre', 'Lechuga',      'cantidad', 1,   'unidad', 'pieza',  'categoria', 'Verdura',   'origen', 'escaner', 'imagenKey', 'ing_lechuga'),
      JSON_OBJECT('nombre', 'Brócoli',      'cantidad', 2,   'unidad', 'piezas', 'categoria', 'Verdura',   'origen', 'manual',  'imagenKey', 'ing_brocoli'),
      JSON_OBJECT('nombre', 'Maíz / Elote', 'cantidad', 3,   'unidad', 'piezas', 'categoria', 'Verdura',   'origen', 'manual',  'imagenKey', 'ing_elote'),
      JSON_OBJECT('nombre', 'Pepino',       'cantidad', 5,   'unidad', 'piezas', 'categoria', 'Verdura',   'origen', 'manual',  'imagenKey', 'ing_pepino'),
      JSON_OBJECT('nombre', 'Huevo',        'cantidad', 6,   'unidad', 'piezas', 'categoria', 'Otros',     'origen', 'escaner', 'imagenKey', 'ing_generico'),
      JSON_OBJECT('nombre', 'Queso',        'cantidad', 1,   'unidad', 'pieza',  'categoria', 'Lácteos',   'origen', 'escaner', 'imagenKey', 'ing_generico'),
      JSON_OBJECT('nombre', 'Leche',        'cantidad', 1,   'unidad', 'litro',  'categoria', 'Lácteos',   'origen', 'manual',  'imagenKey', 'ing_generico'),
      JSON_OBJECT('nombre', 'Atún',         'cantidad', 2,   'unidad', 'latas',  'categoria', 'Enlatados', 'origen', 'manual',  'imagenKey', 'ing_generico'),
      JSON_OBJECT('nombre', 'Pasta',        'cantidad', 500, 'unidad', 'g',      'categoria', 'Otros',     'origen', 'manual',  'imagenKey', 'ing_generico')
    ),
    'favoritos', JSON_ARRAY(
      '6b122587d10d91d6dd6a4443',
      '6b122587d10d91d6dd6a4446',
      '6b122587d10d91d6dd6a4447',
      '6b122587d10d91d6dd6a4448',
      '6b122587d10d91d6dd6a4449',
      '6b122587d10d91d6dd6a4445'
    )
  ),
  '2026-11-13 09:30:00'
);
