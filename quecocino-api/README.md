# ¿Qué Cocino? - Backend API (TiDB Cloud + MongoDB Atlas)

Backend REST API compatible al 100% con la app Android en `C:\androidStudio\corte1\prototipo-quecocino` ([ApiClient.kt](../prototipo-quecocino/app/src/main/java/com/example/prototipo_quecocino/ApiClient.kt)) y con las pantallas de Figma.

## Distribución de bases de datos (exacta de Figma)

### TiDB Cloud (Relacional / Transaccional ACID)
Base de datos `quecocino` ([sql/schema_tidb.sql](sql/schema_tidb.sql), [sql/seed_tidb.sql](sql/seed_tidb.sql)):
- `users`, `password_resets` — Autenticación, recuperación de contraseña y perfil (`María Osuna`)
- `pantry_items`, `shopping_list` — Despensa del usuario, caducidades y lista de compras
- `favorites` — Recetas favoritas del usuario (referencia al `_id` de MongoDB)
- `notifications`, `notification_settings` — Centro de notificaciones y preferencias
- `memberships`, `payment_transactions` — Membresía Gratuita / Premium y pagos (Tarjeta, Mercado Pago, OXXO)
- `backups` — Respaldos y restauración (`que-cocino_respaldo.json`)

### MongoDB Atlas (`Cluster-QueCocino`, base de datos `quecocino`)
- `recipes` — Catálogo de 9 recetas con ingredientes embebidos, pasos, tiempos, fuego e índices (`recipes_filter_and_search`, `recipes_text_search`, `recipes_premium_idx`)
- `cooking_history` — Historial de recetas terminadas, ingredientes descontados y calificación con estrellas
- `ai_scans` — Registro de escaneos del refrigerador con Gemini Vision
- `ingredient_catalog` — Catálogo de ingredientes (sinónimos, unidad, días de caducidad por defecto, `imagen_key`)

## Puesta en marcha

1. Instala dependencias:
   ```powershell
   cd C:\androidStudio\corte1\quecocino-api
   npm install
   ```
2. Copia `.env.example` a `.env` y coloca tus credenciales de TiDB Cloud y MongoDB Atlas.
3. Crea las tablas y datos en TiDB Cloud:
   ```powershell
   npm run init:tidb
   ```
   *(También puedes ejecutar `sql/schema_tidb.sql` y `sql/seed_tidb.sql` directamente en el SQL Editor de TiDB Cloud).*
4. Inicia el servidor:
   ```powershell
   npm start
   ```
5. En `C:\androidStudio\corte1\prototipo-quecocino\local.properties`, cambia `API_URL` a:
   - Emulador Android: `API_URL=http://10.0.2.2:3000/`
   - Teléfono físico en la misma red Wi-Fi: `API_URL=http://<TU_IP_LOCAL>:3000/`

## Usuario de prueba (Figma)
- Correo: `maria.osuna@gmail.com`
- Contraseña: `QueCocino2026!`
