function normalizeText(value) {
  return String(value || '')
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .toLowerCase()
    .trim();
}

function singularizeToken(norm) {
  if (norm.endsWith('es') && norm.length > 4 && !norm.endsWith('tes')) {
    return norm.slice(0, -2);
  }
  if (norm.endsWith('s') && norm.length > 3) {
    return norm.slice(0, -1);
  }
  return norm;
}

function ingredientsMatch(pantryName, recipeIngredientName) {
  const p = normalizeText(pantryName);
  const r = normalizeText(recipeIngredientName);
  if (!p || !r) return false;
  if (p === r || p.includes(r) || r.includes(p)) return true;

  const ps = singularizeToken(p);
  const rs = singularizeToken(r);
  return ps === rs || ps.includes(rs) || rs.includes(ps);
}

function inferImageKey(nombre) {
  const n = normalizeText(nombre);
  if (n.includes('tomate') || n.includes('jitomate')) return 'ing_tomate';
  if (n.includes('zanahoria')) return 'ing_zanahoria';
  if (n.includes('lechuga')) return 'ing_lechuga';
  if (n.includes('brocoli')) return 'ing_brocoli';
  if (n.includes('maiz') || n.includes('elote')) return 'ing_elote';
  if (n.includes('pepino') || n.includes('calabaza')) return 'ing_pepino';
  return 'ing_generico';
}

function formatDateOnly(value) {
  if (!value) return null;
  const s = String(value).trim();
  return s.length >= 10 ? s.slice(0, 10) : s;
}

function calcDaysRemaining(caducidad) {
  if (!caducidad) return null;
  const dateStr = formatDateOnly(caducidad);
  const target = new Date(`${dateStr}T00:00:00`);
  if (Number.isNaN(target.getTime())) return null;
  const now = new Date();
  const today = new Date(now.getFullYear(), now.getMonth(), now.getDate());
  return Math.round((target.getTime() - today.getTime()) / (1000 * 60 * 60 * 24));
}

function formatPantryRow(row) {
  const caducidad = formatDateOnly(row.caducidad);
  return {
    id: Number(row.id),
    nombre: row.nombre,
    cantidad: Number(row.cantidad),
    unidad: row.unidad || 'piezas',
    categoria: row.categoria || 'Otros',
    caducidad,
    diasRestantes: calcDaysRemaining(caducidad),
    origen: row.origen || 'manual',
    imagenKey: row.imagen_key || inferImageKey(row.nombre)
  };
}

function formatMembershipRow(row) {
  const today = new Date().toISOString().slice(0, 10);
  const fechaEscaneos = formatDateOnly(row.fecha_escaneos);
  const escaneosHoy = fechaEscaneos === today ? Number(row.escaneos_hoy || 0) : 0;

  return {
    plan: row.plan || 'gratuito',
    estado: row.estado || 'activa',
    esPremium: Boolean(row.es_premium),
    metodoPago: row.metodo_pago || null,
    ultimos4: row.ultimos4 || null,
    fechaActivacion: formatDateOnly(row.fecha_activacion),
    proximoCobro: formatDateOnly(row.proximo_cobro),
    renovacionAuto: Boolean(row.renovacion_auto),
    escaneosHoy,
    limiteEscaneos: Number(row.limite_escaneos || (row.es_premium ? 30 : 5))
  };
}

function enrichRecipe(doc, pantryFormatted, favoriteSet) {
  const id = String(doc._id);
  const rawIngs = Array.isArray(doc.ingredientes) ? doc.ingredientes : [];
  const rawPasos = Array.isArray(doc.pasos) ? doc.pasos : [];

  const caducanPronto = [];
  const faltantes = [];
  let tienenCount = 0;

  const ingredientes = rawIngs.map((ing) => {
    const match = pantryFormatted.find(
      (p) => Number(p.cantidad) > 0 && ingredientsMatch(p.nombre, ing.nombre)
    );
    const disponible = Boolean(match);
    const diasCaducidad = match ? match.diasRestantes : null;

    if (disponible) {
      tienenCount += 1;
      if (diasCaducidad !== null && diasCaducidad <= 3) {
        caducanPronto.push({ nombre: ing.nombre, diasRestantes: diasCaducidad });
      }
    } else {
      faltantes.push(ing.nombre);
    }

    return {
      nombre: ing.nombre,
      cantidad: Number(ing.cantidad || 1),
      unidad: ing.unidad || 'g',
      disponible,
      diasCaducidad
    };
  });

  const totalIngredientes = ingredientes.length;
  const faltanCount = totalIngredientes - tienenCount;
  let disponibilidad = 'ninguno';
  if (faltanCount === 0) disponibilidad = 'tengo_todo';
  else if (faltanCount <= 2) disponibilidad = 'faltan_pocos';
  else if (tienenCount > 0) disponibilidad = 'coincide';

  return {
    id,
    titulo: doc.titulo,
    categoria: doc.categoria || 'Comidas',
    tiempoMin: Number(doc.tiempo_min || doc.tiempoMin || 20),
    dificultad: doc.dificultad || 'Fácil',
    porciones: Number(doc.porciones || 2),
    premium: Boolean(doc.premium),
    imagenKey: doc.imagen_key || doc.imagenKey || 'receta_pasta_verduras',
    esFavorita: favoriteSet.has(id),
    tienenCount,
    totalIngredientes,
    faltanCount,
    disponibilidad,
    caducanPronto,
    faltantes,
    ingredientes,
    pasos: rawPasos.map((p, idx) => ({
      orden: Number(p.orden || idx + 1),
      titulo: p.titulo || '',
      descripcion: p.descripcion || '',
      necesitas: Array.isArray(p.necesitas) ? p.necesitas : [],
      temporizador_seg: Number(p.temporizador_seg || 0),
      fuego: p.fuego || 'medio'
    }))
  };
}

module.exports = {
  normalizeText,
  ingredientsMatch,
  inferImageKey,
  formatDateOnly,
  calcDaysRemaining,
  formatPantryRow,
  formatMembershipRow,
  enrichRecipe
};
