'use strict';
/* Actividad 3: Paso 2 (univariado), Paso 3 (cruces T1–T12 y E1–E8) y síntesis. Los cálculos llegan de /api/informe. */
const pVal = p => p == null ? '—' : p < 0.001 ? '&lt; 0.001' : p.toFixed(3);
const dec = (n, d = 2) => n == null ? '—' : Number(n).toFixed(d);
const pct = (k, n) => n ? `${k} (${(k * 100 / n).toFixed(1)}%)` : String(k);
const suma = a => a.reduce((s, v) => s + v, 0);
const apiInforme = ruta => api(`/informe/${ruta}`);
const tarjeta = (titulo, cuerpo) => `<div class="card"><h3>${esc(titulo)}</h3>${cuerpo}</div>`;

/* ======================= PASO 2 ======================= */
async function vistaPaso2() {
  const r = await apiInforme(`univariado?modulo=${M()}`);
  if (!r.totalRegistros) { V().innerHTML = vacioDatos(); return; }
  const pend = [];
  const cards = r.variables.map(v => {
    const id = uid();
    pend.push([id, v]);
    return `<div class="card"><h3>${esc(v.etiqueta)}<span class="chip">n=${v.n}</span></h3><p class="lead">Alimenta ${v.cruces.join(', ')} · ${v.faltantes} vacíos (no se imputan)</p>
      <div class="alto s"><canvas id="${id}"></canvas></div>${tabla(['Categoría agrupada', 'n (% del n válido)'], v.categorias.map(c => [esc(c.valor), pct(c.fi, v.n)]))}</div>`;
  }).join('');
  V().innerHTML = `<h2>Paso 2 · Análisis univariado</h2><p class="lead">Variables de los cruces con las agrupaciones de la sección 3.6 del informe. Para ver cada pregunta sin agrupar use Frecuencias y Numéricas.</p>
    ${tarjeta('Variables numéricas e índices', tabla(['Variable', 'n válido', 'Media', 'Mediana', 'Mínimo', 'Máximo'], r.numericas.map(z => [esc(z.etiqueta), z.n, dec(z.media), dec(z.mediana), dec(z.minimo), dec(z.maximo)])))}
    ${r.alfas ? `<div style="margin-top:16px">${tarjeta('Alfa de Cronbach de los índices (casos completos)', tabla(['Índice', 'n', 'Alfa'], r.alfas.map(a => [esc(a.indice), a.detalle.n, dec(a.detalle.alfa)])) + '<p class="interp">Escala 1 a 3; «No sabe» queda vacío. Valoración exige al menos 4 de 6 ítems y vinculación al menos 6 de 11.</p>')}</div>` : ''}
    <div class="grid" style="margin-top:16px">${cards}</div>`;
  pend.forEach(([id, v]) => crearChart(id, {type: 'bar', data: {labels: v.categorias.map(c => c.valor), datasets: [{label: 'Frecuencia', data: v.categorias.map(c => c.fi), backgroundColor: v.categorias.map((_, i) => color(i))}]},
    options: {...opcionesBase, indexAxis: 'y', plugins: {legend: {display: false}}, scales: {x: {beginAtZero: true, ticks: {precision: 0}}}}}));
}

/* ======================= PASO 3 ======================= */
function htmlCruce(c, ids) {
  const nf = c.observado.map(suma);
  const nc = c.columnas.map((_, j) => suma(c.observado.map(f => f[j])));
  const cruzada = tabla([`${c.etiquetaX} \\ ${c.etiquetaY}`, ...c.columnas, 'n fila'],
    [...c.filas.map((f, i) => [esc(f), ...c.observado[i].map(v => pct(v, nf[i])), nf[i]]), ['Total', ...nc.map(v => pct(v, c.n)), c.n]]);
  const esperadas = c.esperado ? tabla(['FE', ...c.columnas], c.filas.map((f, i) => [esc(f), ...c.esperado[i].map(v => dec(v))])) : '';
  const filasPrueba = c.esperado ? [
    ['Regla de Cochran', `FE mínima ${dec(c.feMinima)}; ${c.celdasBajas} celda(s) con FE &lt; 5: ${c.cochran ? 'se cumple' : 'no se cumple'}`],
    ['Prueba', esc(c.prueba)],
    ...(c.p == null ? [] : [[c.cochran ? 'χ² (gl) y valor crítico' : 'χ² de referencia (no confiable)', `${dec(c.chi2)} (${c.gl})${c.cochran ? ` · crítico ${dec(c.critico, 3)}` : ''}`],
      ['p-valor', `<b>${pVal(c.p)}</b>`], ...(c.pFisher != null && c.cochran ? [['Fisher exacta (referencia)', pVal(c.pFisher)]] : []),
      ...(c.or != null ? [['Razón de momios (a·d)/(b·c)', dec(c.or)]] : []), ['V de Cramér', dec(c.v)],
      ['Decisión (α = 0,05)', c.rechaza ? 'Se rechaza H0' : 'No se rechaza H0']]),
    ...(c.spearman ? [['Spearman (referencia)', `ρ = ${dec(c.spearman.rho)} · p ${pVal(c.spearman.p)}`]] : [])] : [];
  const residuos = c.residuos ? `<h3 style="margin-top:12px">Residuos ajustados (* |z| ≥ ${dec(c.limiteResiduo)})</h3>${tabla(['z', ...c.columnas], c.filas.map((f, i) => [esc(f), ...c.residuos[i].map(v => `<span style="background:${colResid(v)};padding:0 4px">${dec(v)}${Math.abs(v) >= c.limiteResiduo ? ' *' : ''}</span>`)]))}` : '';
  const terceras = c.z.map((z, k) => `<div class="card"><h3>Mediana de ${esc(z.etiqueta.toLowerCase())} por celda</h3><div class="alto"><canvas id="${ids.z[k]}"></canvas></div>
    ${tabla([c.etiquetaX, c.etiquetaY, 'n celda', 'n válido z', 'Media', 'Mediana'], z.celdas.map(d => [esc(d.x), esc(d.y), d.n, d.nz, dec(d.media, 1), dec(d.mediana, 1)]))}</div>`).join('');
  return `<section id="cruce-${c.id}" style="margin-bottom:28px"><h2>${c.id} · ${esc(c.titulo)} <span class="chip">n=${c.n}</span></h2>${interp(c.lectura)}
    <div class="grid2" style="margin-top:12px">
      <div class="card"><h3>Tabulación cruzada, n (% por fila)</h3>${cruzada}<div class="alto" style="margin-top:12px"><canvas id="${ids.barras}"></canvas></div></div>
      <div class="card"><h3>Prueba estadística</h3>${filasPrueba.length ? `<div class="scroll"><table class="kv"><tbody>${filasPrueba.map(f => `<tr><td>${f[0]}</td><td>${f[1]}</td></tr>`).join('')}</tbody></table></div>` : `<p class="lead">${esc(c.motivo)}</p>`}
        ${esperadas ? `<details><summary>Frecuencias esperadas</summary>${esperadas}</details>` : ''}${residuos}</div>
      ${terceras}
    </div></section>`;
}
function pintarCruce(c, ids) {
  const nf = c.observado.map(suma);
  crearChart(ids.barras, {type: 'bar', data: {labels: c.filas, datasets: c.columnas.map((col, j) => ({label: col, backgroundColor: color(j), data: c.observado.map((f, i) => +(f[j] * 100 / (nf[i] || 1)).toFixed(1))}))},
    options: {...opcionesBase, scales: {x: {stacked: true}, y: {stacked: true, max: 100, title: {display: true, text: '% por fila'}}}}});
  c.z.forEach((z, k) => crearChart(ids.z[k], {type: 'bar', data: {labels: c.filas, datasets: c.columnas.map((col, j) => ({label: col, backgroundColor: color(j),
    data: c.filas.map(f => { const d = z.celdas.find(d => d.x === f && d.y === col); return d ? d.mediana : null; })}))},
    options: {...opcionesBase, scales: {y: {beginAtZero: true}}, plugins: {tooltip: {callbacks: {label: t => { const d = z.celdas.find(d => d.x === c.filas[t.dataIndex] && d.y === c.columnas[t.datasetIndex]); return `${t.dataset.label}: mediana ${dec(d.mediana, 1)} (n = ${d.nz})`; }}}}}}));
}
async function vistaCruces() {
  const r = await apiInforme(`cruces?modulo=${M()}`);
  if (!r.totalRegistros) { V().innerHTML = vacioDatos(); return; }
  const pend = r.cruces.map(c => [c, {barras: uid(), z: c.z.map(() => uid())}]);
  const e6Id = uid(), e7Id = uid();
  let extra = '';
  if (r.e6) {
    const e = r.e6, s = r.e7.spearman;
    extra = `<section id="cruce-E6" style="margin-bottom:28px"><h2>E6 · Cargos de los titulados × tamaño <span class="chip">n=${e.n}</span></h2>
      <div class="grid2"><div class="card"><div class="alto"><canvas id="${e6Id}"></canvas></div></div><div class="card">
      ${tabla(['Cargo', `Micro o pequeña (n=${e.nMicro})`, `Mediana o grande (n=${e.nGrande})`, 'p de Fisher'], e.cargos.map(c => [esc(c.cargo), pct(c.micro, e.nMicro), pct(c.grande, e.nGrande), pVal(c.p)]))}
      ${interp(`Seis contrastes exploratorios con α corregido = ${dec(e.alfaCorregido, 4)}: ${e.cargos.filter(c => c.p != null && c.p <= e.alfaCorregido).length} lo cumplen. Media de cargos: ${dec(e.mediaMicro)} frente a ${dec(e.mediaGrande)} (medianas ${dec(e.medianaMicro, 1)} y ${dec(e.medianaGrande, 1)}).`)}</div></div></section>
      <section id="cruce-E7" style="margin-bottom:28px"><h2>E7 · Vinculación y consulta con la carrera</h2>
      <div class="grid2"><div class="card"><h3>Índice de vinculación (1 a 3) por grupo</h3><div class="alto"><canvas id="${e7Id}"></canvas></div>
        ${tabla(['Grupo', 'n', 'n con índice', 'Media', 'Mediana'], r.e7.grupos.map(g => [esc(g.grupo), g.n, g.nz, dec(g.media), dec(g.mediana)]))}</div>
      <div class="card"><h3>«Consultado sobre el desempeño» por tipo</h3>${tabla(['Tipo', 'Totalmente en desacuerdo', 'Parcialmente de acuerdo', 'Totalmente de acuerdo', 'No sabe'],
        r.e7.consultado.map(c => { const n = c.desacuerdo + c.parcial + c.acuerdo; return [esc(c.tipo), pct(c.desacuerdo, n), pct(c.parcial, n), pct(c.acuerdo, n), c.noSabe]; }))}
        ${s ? interp(`Spearman entre los índices de valoración y vinculación: ρ = ${dec(s.rho)}, p = ${s.p.toFixed(4)}, n = ${s.n}. No indica causalidad.`) : ''}</div></div></section>`;
  }
  const indice = [...r.cruces.map(c => c.id), ...(r.e6 ? ['E6', 'E7'] : [])].sort((a, b) => a.localeCompare(b, 'es', {numeric: true}));
  V().innerHTML = `<h2>Paso 3 · Cruces ${M() === 'titulados' ? 'T1–T12' : 'E1–E8'}</h2><p class="lead">x × y con z descriptiva. χ² si se cumple Cochran; Fisher en tablas 2 × 2 si no se cumple; en tablas mayores solo se describe.</p>
    <div class="barra">${indice.map(i => `<button class="btn sec" data-ir="${i}">${i}</button>`).join('')}</div>
    <div id="lista-cruces">${pend.map(([c, ids]) => htmlCruce(c, ids)).join('')}${extra}</div>`;
  const lista = $('#lista-cruces');
  [...lista.children].sort((a, b) => a.id.localeCompare(b.id, 'es', {numeric: true})).forEach(s => lista.appendChild(s));
  $$('[data-ir]').forEach(b => b.onclick = () => document.getElementById('cruce-' + b.dataset.ir).scrollIntoView({behavior: 'smooth'}));
  pend.forEach(([c, ids]) => pintarCruce(c, ids));
  if (r.e6) {
    const e = r.e6;
    crearChart(e6Id, {type: 'bar', data: {labels: e.cargos.map(c => c.cargo), datasets: [['Micro o pequeña', 'micro', e.nMicro], ['Mediana o grande', 'grande', e.nGrande]].map((g, i) => ({label: g[0], backgroundColor: color(i), data: e.cargos.map(c => +(c[g[1]] * 100 / (g[2] || 1)).toFixed(1))}))},
      options: {...opcionesBase, scales: {y: {beginAtZero: true, max: 100}}}});
    crearChart(e7Id, {type: 'bar', data: {labels: r.e7.grupos.map(g => g.grupo), datasets: [{label: 'Mediana', data: r.e7.grupos.map(g => g.mediana), backgroundColor: color(0)}]},
      options: {...opcionesBase, plugins: {legend: {display: false}}, scales: {y: {min: 0, max: 3}}}});
  }
}

/* ======================= SÍNTESIS ======================= */
/* Texto de la sección 10 del informe (base: 143 titulados y 53 respuestas de empleadores). No se recalcula. */
const HALLAZGOS = [
  'La falta de empleo se concentra en las personas de 19 a 26 años (T5): 40,5% no trabaja al momento de la encuesta, frente a 8,9% y 8,2% en los otros grupos.',
  'Cada área de posgrado atrae a edades distintas (T3, sensible a la agrupación de la edad), aunque el interés en posgrado es alto en todas (83,2%).',
  'Satisfacción y concordancia van juntas, pero no son lo mismo (T8): 23,8% de los satisfechos no ve concordancia con lo que piden los empleos.',
  'El posgrado se financia casi siempre con recursos propios (91,5%); la diferencia por nivel no es concluyente (T1).',
  'Tipo y tamaño de organización están mezclados (E4): no atribuir las diferencias público–privado solo al tipo.',
  'La vinculación es baja según los empleadores (mediana 1,73 sobre 3) y 55,9% de los titulados quiere una red oficial. Son constructos distintos.',
  '28,3% de los empleadores pide formación complementaria o posgrado y 83,2% de los titulados declara interés: no son comparables directamente.'
];
const RECOMENDACIONES = [
  ['Explorar fuentes de becas y convenios para el posgrado', '91,5% pagó con recursos propios', 'Descriptiva'],
  ['Diseñar la oferta de posgrado por perfil de edad y evaluar el lugar preferido', 'T3', 'Supera Bonferroni; sensible a la agrupación'],
  ['Reforzar la inserción de las personas de 19 a 26 años', 'T5', 'Supera Bonferroni'],
  ['Institucionalizar la consulta a empleadores', 'E7', 'Descriptiva; «No sabe» de hasta 28%'],
  ['Considerar una red oficial de titulados', 'T12', 'Indicio'],
  ['Revisar la coherencia entre perfil y trabajo y las asignaturas', 'T8 y descriptivos', 'T8 supera Bonferroni'],
  ['Mejorar el instrumento', 'Versiones del formulario y vacíos sin explicación', 'Calidad de datos']
];
const LIMITACIONES = [
  'Muestras voluntarias, no probabilísticas y sin tamaño poblacional conocido: los resultados describen a quienes respondieron.',
  'Las agrupaciones se definieron después de observar los datos.',
  'Una prueba no significativa no demuestra independencia; hay celdas pequeñas.',
  'La variable z solo se describe; ningún cruce prueba causalidad.',
  'Titulados y empleadores usan escalas y preguntas distintas: se comparan tendencias, no porcentajes.'
];
async function vistaSintesis() {
  const r = await apiInforme('sintesis');
  if (!r.nTitulados && !r.nEmpleadores) { V().innerHTML = vacioDatos(); return; }
  const si = v => v == null ? '—' : v <= 0.05 ? 'Sí' : 'No';
  const filas = r.pruebas.map(c => [esc(`${c.id} · ${c.titulo}`), c.n, esc(c.prueba), c.p == null ? '—' : c.prueba === 'Chi-cuadrado' ? `χ² (${c.gl}) = ${dec(c.chi2)}` : `OR = ${dec(c.or)}`,
    pVal(c.p), dec(c.v == null ? null : c.v), pVal(c.pBonferroni), pVal(c.pHolm), pVal(c.pBH), si(c.pBonferroni), esc(c.fuerza || 'Solo descriptivo')]);
  const w = r.altaProbabilidad;
  const lista = a => `<ul class="hall">${a.map(t => `<li>${esc(t)}</li>`).join('')}</ul>`;
  V().innerHTML = `<div class="barra"><div><h2 style="margin:0">Síntesis del informe</h2><p class="lead" style="margin:0">${r.nTitulados} titulados y ${r.nEmpleadores} respuestas de empleadores</p></div>
      <button class="btn sec" style="margin-left:auto" onclick="window.print()">Imprimir / PDF</button></div>
    <div class="kpis"><div class="kpi"><b>${r.m}</b><span>pruebas en la familia principal</span></div><div class="kpi"><b>${r.umbral == null ? '—' : dec(r.umbral, 4)}</b><span>umbral de Bonferroni</span></div>
      <div class="kpi"><b>${r.pruebas.filter(c => c.fuerza === 'Robusto').map(c => c.id).join(', ') || 'ninguno'}</b><span>cruces robustos</span></div>
      ${w ? `<div class="kpi"><b>${(w.k * 100 / w.n).toFixed(1)}%</b><span>alta probabilidad de contratar (${w.k} de ${w.n}) · IC 95% Wilson ${(w.wilson[0] * 100).toFixed(1)}%–${(w.wilson[1] * 100).toFixed(1)}%</span></div>` : ''}</div>
    ${tarjeta('Pruebas consolidadas y corrección por pruebas múltiples', tabla(['Cruce', 'n', 'Prueba', 'Estadístico', 'p', 'V', 'p Bonferroni', 'p Holm', 'p B-H', '¿Sobrevive Bonferroni?', 'Lectura'], filas))}
    <div style="margin-top:16px">${tarjeta('Hallazgos clave (texto del informe, base 143 y 53)', lista(HALLAZGOS))}</div>
    <div style="margin-top:16px">${tarjeta('Recomendaciones para la Carrera (texto del informe)', tabla(['Recomendación', 'Respaldo', 'Fuerza de la evidencia'], RECOMENDACIONES.map(f => f.map(esc))))}</div>
    <div style="margin-top:16px">${tarjeta('Limitaciones', lista(LIMITACIONES))}</div>`;
}
