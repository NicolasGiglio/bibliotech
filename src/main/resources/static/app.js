/**
 * BiblioTech — panel web. JavaScript puro que consume la API REST de Spring Boot.
 */
'use strict';

// ------------------------------------------------------------------ API
async function api(ruta, opciones = {}) {
    const resp = await fetch(`api/${ruta}`, {
        headers: { 'Content-Type': 'application/json' },
        ...opciones,
    });
    const datos = resp.status === 204 ? null : await resp.json();
    if (!resp.ok) {
        const error = new Error(datos?.mensaje || 'Error inesperado');
        error.campos = datos?.campos || {};
        throw error;
    }
    return datos;
}
const enviar = (ruta, cuerpo) => api(ruta, { method: 'POST', body: JSON.stringify(cuerpo ?? {}) });

// ------------------------------------------------------------------ utilidades
const $ = (s) => document.querySelector(s);
const $$ = (s) => document.querySelectorAll(s);
const moneda = new Intl.NumberFormat('es-AR', { style: 'currency', currency: 'ARS' });
const fecha = (iso) => iso ? new Date(`${iso}T00:00`).toLocaleDateString('es-AR', { day: '2-digit', month: 'short', year: 'numeric' }) : '—';
const fechaCorta = (iso) => iso ? new Date(`${iso}T00:00`).toLocaleDateString('es-AR') : '—';
const esc = (t) => String(t ?? '').replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));

function toast(mensaje, error = false) {
    const t = $('#toast');
    t.textContent = mensaje;
    t.className = `visible${error ? ' error' : ''}`;
    clearTimeout(t._id);
    t._id = setTimeout(() => (t.className = ''), 3500);
}

/** Color estable de "portada" a partir del título. */
function colorPortada(texto) {
    const paleta = ['#1f5f4a', '#7c3a2d', '#2d4a7c', '#8a6418', '#5b3a72', '#2f6b6b', '#6b4f2f'];
    let h = 0;
    for (const c of texto) h = (h * 31 + c.charCodeAt(0)) >>> 0;
    return paleta[h % paleta.length];
}
const iniciales = (t) => t.split(/\s+/).filter((p) => p.length > 2).slice(0, 2).map((p) => p[0]).join('').toUpperCase() || t[0];

const ETIQUETA_ESTADO = {
    ACTIVO: '<span class="etiqueta ok">Activo</span>',
    VENCIDO: '<span class="etiqueta mal">Vencido</span>',
    DEVUELTO: '<span class="etiqueta neutra">Devuelto</span>',
};

// ------------------------------------------------------------------ vistas
const vistas = {
    async panel() {
        const [e, vencidos] = await Promise.all([api('estadisticas'), api('prestamos?estado=VENCIDO')]);
        $('#kpis').innerHTML = `
            <article class="kpi"><span>Títulos en catálogo</span><strong>${e.titulos}</strong><small>${e.ejemplares} ejemplares</small></article>
            <article class="kpi"><span>Disponibles</span><strong>${e.ejemplaresDisponibles}</strong><small>${e.ejemplares - e.ejemplaresDisponibles} prestados</small></article>
            <article class="kpi"><span>Préstamos activos</span><strong>${e.prestamosActivos}</strong><small>${e.socios} socios</small></article>
            <article class="kpi ${e.prestamosVencidos ? 'alerta' : ''}"><span>Vencidos</span><strong>${e.prestamosVencidos}</strong><small>Multas: ${moneda.format(e.multasPendientes)}</small></article>`;

        $('#listaVencidos').innerHTML = vencidos.length ? vencidos.map((p) => `
            <div class="item-vencido">
                <div><strong>${esc(p.libro)}</strong><small>${esc(p.socio)} · venció el ${fecha(p.fechaVencimiento)} (${p.diasAtraso} días)</small></div>
                <div class="der"><span class="multa">${moneda.format(p.multa)}</span><br>
                    <button class="btn btn-chico" data-devolver="${p.id}">Registrar devolución</button></div>
            </div>`).join('') : '<p class="vacio">No hay préstamos vencidos. 🎉</p>';

        const max = Math.max(1, ...e.masPrestados.map((r) => r.prestamos));
        $('#ranking').innerHTML = e.masPrestados.map((r) => `
            <li><strong>${esc(r.titulo)}</strong><small>${r.prestamos} préstamo${r.prestamos === 1 ? '' : 's'}</small>
                <div class="barra"><div style="width:${(r.prestamos / max) * 100}%"></div></div></li>`).join('')
            || '<p class="vacio">Todavía no hay préstamos.</p>';
    },

    async catalogo() {
        const q = $('#buscarLibro').value.trim();
        const libros = await api(`libros${q ? `?q=${encodeURIComponent(q)}` : ''}`);
        $('#resumenCatalogo').textContent = `${libros.length} título${libros.length === 1 ? '' : 's'}${q ? ` para «${q}»` : ''}`;
        $('#gridLibros').innerHTML = libros.length ? libros.map((l) => `
            <article class="libro">
                <div class="portada" style="background:${colorPortada(l.titulo)}">${esc(iniciales(l.titulo))}</div>
                <div class="libro-info">
                    <h3>${esc(l.titulo)}</h3>
                    <p>${esc(l.autor)} · ${l.anio}</p>
                    <p>${l.genero ? `<span class="etiqueta neutra">${esc(l.genero)}</span>` : ''}</p>
                    <div class="disponibilidad">
                        <span class="etiqueta ${l.ejemplaresDisponibles ? 'ok' : 'mal'}">${l.ejemplaresDisponibles}/${l.ejemplaresTotales} disponibles</span>
                        <button class="btn btn-chico" data-prestar="${l.isbn}" ${l.ejemplaresDisponibles ? '' : 'disabled'}>Prestar</button>
                    </div>
                </div>
            </article>`).join('') : '<p class="vacio">No se encontraron libros.</p>';
    },

    async socios() {
        const socios = await api('socios');
        $('#tablaSocios').innerHTML = `
            <thead><tr><th>#</th><th>Socio</th><th>Tipo</th><th>Préstamos</th><th>Estado</th></tr></thead>
            <tbody>${socios.map((s) => `
                <tr>
                    <td>${s.id}</td>
                    <td><strong>${esc(s.nombre)}</strong><small>${esc(s.email)}</small></td>
                    <td><span class="etiqueta ${s.tipo === 'PREMIUM' ? 'oro' : 'neutra'}">${s.tipo === 'PREMIUM' ? '★ Premium' : 'Estándar'}</span></td>
                    <td>${s.prestamosActivos} / ${s.maxPrestamos}</td>
                    <td>${s.tieneVencidos ? '<span class="etiqueta mal">Con vencidos</span>' : '<span class="etiqueta ok">Al día</span>'}</td>
                </tr>`).join('')}</tbody>`;
    },

    async prestamos() {
        const estado = $('#filtroPrestamos .activo').dataset.estado;
        const prestamos = await api(`prestamos${estado ? `?estado=${estado}` : ''}`);
        $('#tablaPrestamos').innerHTML = prestamos.length ? `
            <thead><tr><th>#</th><th>Libro</th><th>Socio</th><th>Prestado</th><th>Vence</th><th>Estado</th><th class="der"></th></tr></thead>
            <tbody>${prestamos.map((p) => `
                <tr>
                    <td>${p.id}</td>
                    <td><strong>${esc(p.libro)}</strong></td>
                    <td>${esc(p.socio)}</td>
                    <td class="nowrap">${fechaCorta(p.fechaPrestamo)}</td>
                    <td class="nowrap">${fechaCorta(p.fechaVencimiento)}${p.diasAtraso ? `<small class="multa">${p.diasAtraso} días · ${moneda.format(p.multa)}</small>` : ''}</td>
                    <td>${ETIQUETA_ESTADO[p.estado]}${p.fechaDevolucion ? `<small>${fechaCorta(p.fechaDevolucion)}</small>` : ''}</td>
                    <td class="der">${p.estado !== 'DEVUELTO' ? `<button class="btn btn-chico" data-devolver="${p.id}">Devolver</button>` : ''}</td>
                </tr>`).join('')}</tbody>` : '<tbody><tr><td class="vacio">No hay préstamos con ese filtro.</td></tr></tbody>';
    },
};

async function mostrarVista() {
    const nombre = location.hash.slice(1) in vistas ? location.hash.slice(1) : 'panel';
    $$('.vista').forEach((v) => v.classList.toggle('visible', v.id === `vista-${nombre}`));
    $$('#menu a').forEach((a) => a.classList.toggle('activo', a.dataset.vista === nombre));
    try {
        await vistas[nombre]();
    } catch (err) {
        toast(err.message, true);
    }
}
const refrescar = () => mostrarVista();

// ------------------------------------------------------------------ formularios
async function abrirPrestamo(isbnElegido) {
    const [libros, socios] = await Promise.all([api('libros'), api('socios')]);
    const form = $('#dlgPrestamo form');
    form.isbn.innerHTML = '<option value="">Elegí un libro…</option>' + libros.map((l) =>
        `<option value="${l.isbn}" ${l.ejemplaresDisponibles ? '' : 'disabled'} ${l.isbn === isbnElegido ? 'selected' : ''}>
            ${esc(l.titulo)} (${l.ejemplaresDisponibles} disp.)</option>`).join('');
    form.socioId.innerHTML = '<option value="">Elegí un socio…</option>' + socios.map((s) =>
        `<option value="${s.id}" data-dias="${s.diasPrestamo}">#${s.id} ${esc(s.nombre)} · ${s.prestamosActivos}/${s.maxPrestamos}${s.tieneVencidos ? ' ⚠' : ''}</option>`).join('');
    abrir('#dlgPrestamo');
}

function abrir(selector) {
    const dlg = $(selector);
    const form = dlg.querySelector('form');
    if (selector !== '#dlgPrestamo') form.reset();
    form.querySelector('.error-form').hidden = true;
    form.querySelectorAll('.invalido').forEach((i) => i.classList.remove('invalido'));
    $('#infoVencimiento').textContent = '';
    dlg.showModal();
    form.querySelector('input:not([type=radio]), select')?.focus();
}

$('#dlgPrestamo form').socioId.addEventListener('change', (ev) => {
    const dias = ev.target.selectedOptions[0]?.dataset.dias;
    if (!dias) { $('#infoVencimiento').textContent = ''; return; }
    const vence = new Date();
    vence.setDate(vence.getDate() + Number(dias));
    $('#infoVencimiento').textContent = `Vence el ${vence.toLocaleDateString('es-AR')} (${dias} días).`;
});

$$('dialog form').forEach((form) => {
    form.addEventListener('submit', async (ev) => {
        ev.preventDefault();
        const errorBox = form.querySelector('.error-form');
        form.querySelectorAll('.invalido').forEach((i) => i.classList.remove('invalido'));
        if (!form.checkValidity()) { form.reportValidity(); return; }

        const datos = Object.fromEntries(new FormData(form));
        ['anio', 'ejemplares', 'socioId'].forEach((k) => { if (k in datos) datos[k] = Number(datos[k]); });

        try {
            const r = await enviar(form.dataset.recurso, datos);
            form.closest('dialog').close();
            const mensajes = {
                libros: `Libro guardado: ${r.titulo}`,
                socios: `Socio #${r.id} registrado: ${r.nombre}`,
                prestamos: `Préstamo #${r.id}: «${r.libro}» vence el ${fecha(r.fechaVencimiento)}`,
            };
            toast(mensajes[form.dataset.recurso]);
            refrescar();
        } catch (err) {
            Object.keys(err.campos).forEach((campo) => form.elements[campo]?.classList.add('invalido'));
            errorBox.textContent = Object.keys(err.campos).length ? Object.values(err.campos).join(' · ') : err.message;
            errorBox.hidden = false;
        }
    });
});

// ------------------------------------------------------------------ eventos globales
document.addEventListener('click', async (ev) => {
    const el = ev.target.closest('[data-accion], [data-prestar], [data-devolver], [data-cerrar]');
    if (!el) return;
    try {
        if (el.dataset.cerrar !== undefined) el.closest('dialog').close();
        else if (el.dataset.accion === 'nuevo-libro') abrir('#dlgLibro');
        else if (el.dataset.accion === 'nuevo-socio') abrir('#dlgSocio');
        else if (el.dataset.accion === 'nuevo-prestamo') await abrirPrestamo();
        else if (el.dataset.prestar) await abrirPrestamo(el.dataset.prestar);
        else if (el.dataset.devolver) {
            const r = await enviar(`prestamos/${el.dataset.devolver}/devolucion`);
            toast(r.multa > 0 ? `Devuelto con atraso. Multa a cobrar: ${moneda.format(r.multa)}` : r.mensaje);
            refrescar();
        }
    } catch (err) {
        toast(err.message, true);
    }
});

$('#filtroPrestamos').addEventListener('click', (ev) => {
    if (ev.target.tagName !== 'BUTTON') return;
    $$('#filtroPrestamos button').forEach((b) => b.classList.toggle('activo', b === ev.target));
    vistas.prestamos();
});

let temporizador;
$('#buscarLibro').addEventListener('input', () => {
    clearTimeout(temporizador);
    temporizador = setTimeout(() => vistas.catalogo(), 250);
});

$('#fechaHoy').textContent = new Date().toLocaleDateString('es-AR', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' });
window.addEventListener('hashchange', mostrarVista);
mostrarVista();
