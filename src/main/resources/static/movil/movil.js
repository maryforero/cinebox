// CineBox Móvil (HU-17): toda la información sale de la API GraphQL en /graphql.
// La sesión es la misma de la web: si el usuario inició sesión como Cliente, puede reservar.
(function () {
    'use strict';

    const pantalla = document.getElementById('pantalla');
    const pesos = n => '$' + Number(n).toLocaleString('es-CO');
    const estado = { fecha: new Date(), funcion: null, elegidas: new Set() };

    // ---------------------------------------------------------------
    // Cliente GraphQL
    // ---------------------------------------------------------------
    async function graphql(consulta, variables) {
        document.getElementById('consultaApi').textContent = consulta.trim() + (variables ? '\n\nvariables: ' + JSON.stringify(variables) : '');
        const r = await fetch('/graphql', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json', 'Accept': 'application/json' },
            credentials: 'same-origin',
            body: JSON.stringify({ query: consulta, variables })
        });
        const json = await r.json();
        document.getElementById('respuestaApi').textContent = JSON.stringify(json, null, 2).slice(0, 3000);
        if (json.errors && json.errors.length) {
            const e = new Error(json.errors[0].message);
            e.tipo = json.errors[0].extensions && json.errors[0].extensions.classification;
            throw e;
        }
        return json.data;
    }

    function aviso(texto, error) {
        const caja = document.getElementById('aviso');
        caja.textContent = texto;
        caja.className = 'aviso' + (error ? ' error' : '');
        caja.hidden = false;
        clearTimeout(aviso.t);
        aviso.t = setTimeout(() => { caja.hidden = true; }, 3500);
    }

    const iso = d => d.getFullYear() + '-' + String(d.getMonth() + 1).padStart(2, '0') + '-' + String(d.getDate()).padStart(2, '0');
    const hora12 = h => { const [H, M] = h.split(':').map(Number); return ((H % 12) || 12) + ':' + String(M).padStart(2, '0') + (H < 12 ? ' a. m.' : ' p. m.'); };
    const esc = t => String(t).replace(/[&<>"]/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' }[c]));

    // ---------------------------------------------------------------
    // Cartelera
    // ---------------------------------------------------------------
    async function verCartelera() {
        const dias = [...Array(7)].map((_, i) => { const d = new Date(); d.setDate(d.getDate() + i); return d; });
        const fmt = new Intl.DateTimeFormat('es-CO', { weekday: 'short' });
        pantalla.innerHTML = `
            <div class="dias">${dias.map((d, i) => `<button class="dia ${iso(d) === iso(estado.fecha) ? 'activo' : ''}" data-fecha="${iso(d)}">
                <small>${i === 0 ? 'Hoy' : fmt.format(d).replace('.', '')}</small><b>${d.getDate()}</b></button>`).join('')}</div>
            <div id="lista" class="cargando">Cargando cartelera…</div>`;
        pantalla.querySelectorAll('.dia').forEach(b => b.onclick = () => {
            const [y, m, d] = b.dataset.fecha.split('-').map(Number);
            estado.fecha = new Date(y, m - 1, d);
            verCartelera();
        });
        try {
            const datos = await graphql(`
query Cartelera($fecha: String) {
  cartelera(fecha: $fecha) {
    pelicula { id titulo clasificacion duracionMin generos }
    funciones { id hora sala formato precioBase sillasLibres agotada }
  }
}`, { fecha: iso(estado.fecha) });
            const lista = document.getElementById('lista');
            lista.classList.remove('cargando');
            if (!datos.cartelera.length) {
                lista.innerHTML = '<p class="vacio"><i class="bi bi-camera-reels"></i><br>No hay funciones este día.</p>';
                return;
            }
            lista.innerHTML = datos.cartelera.map(pc => `
                <article class="peli">
                    <img src="/peliculas/${pc.pelicula.id}/poster" alt="" onerror="this.style.visibility='hidden'">
                    <div>
                        <h2>${esc(pc.pelicula.titulo)}</h2>
                        <p class="meta"><span class="clas">${esc(pc.pelicula.clasificacion)}</span> ${pc.pelicula.duracionMin} min · ${esc(pc.pelicula.generos.join(', '))}</p>
                        <div class="horas">${pc.funciones.map(f => `
                            <button class="hora ${f.agotada ? 'agotada' : ''}" data-id="${f.id}" ${f.agotada ? 'disabled' : ''}>
                                <b>${hora12(f.hora)}</b><small>${esc(f.sala)} · ${f.agotada ? 'Agotada' : f.sillasLibres + ' libres'}</small>
                            </button>`).join('')}</div>
                    </div>
                </article>`).join('');
            lista.querySelectorAll('.hora:not(.agotada)').forEach(b => b.onclick = () => verMapa(Number(b.dataset.id)));
        } catch (e) {
            document.getElementById('lista').textContent = e.message;
        }
    }

    // ---------------------------------------------------------------
    // Mapa de sillas y reserva
    // ---------------------------------------------------------------
    async function verMapa(idFuncion) {
        estado.elegidas.clear();
        pantalla.innerHTML = '<div class="cargando">Cargando sillas…</div>';
        try {
            const datos = await graphql(`
query Sillas($id: ID!) {
  sillasDisponibles(funcionId: $id) {
    pelicula filas columnas
    funcion { id fecha hora sala formato sillasLibres }
    sillas { id etiqueta fila numero tipo precio ocupada }
  }
}`, { id: idFuncion });
            const m = datos.sillasDisponibles;
            estado.funcion = m;
            const filas = {};
            m.sillas.forEach(s => (filas[s.fila] = filas[s.fila] || []).push(s));
            pantalla.innerHTML = `
                <button class="volver"><i class="bi bi-chevron-left"></i> Cartelera</button>
                <h1>${esc(m.pelicula)}</h1>
                <p class="meta">${m.funcion.fecha} · ${hora12(m.funcion.hora)} · ${esc(m.funcion.sala)} · ${m.funcion.formato} · ${m.funcion.sillasLibres} libres</p>
                <div class="pantalla-cine">PANTALLA</div>
                <div class="mapa">${Object.entries(filas).map(([fila, sillas]) => `
                    <div class="fila"><span>${fila}</span>${sillas.map(s => `
                        <button class="silla ${s.ocupada ? 'ocupada' : s.tipo === 'PREFERENCIAL' ? 'pref' : ''}" data-id="${s.id}"
                            data-precio="${s.precio}" data-etiqueta="${s.etiqueta}" ${s.ocupada ? 'disabled' : ''}>${s.numero}</button>`).join('')}</div>`).join('')}
                </div>
                <div class="resumen">
                    <div><small id="elegidas">Elige hasta 8 sillas</small><b id="total">$0</b></div>
                    <button class="primario" id="btnReservar" disabled>Reservar</button>
                </div>`;
            pantalla.querySelector('.volver').onclick = verCartelera;
            pantalla.querySelectorAll('.silla:not(.ocupada)').forEach(b => b.onclick = () => {
                const id = b.dataset.id;
                if (estado.elegidas.has(id)) { estado.elegidas.delete(id); b.classList.remove('elegida'); }
                else if (estado.elegidas.size < 8) { estado.elegidas.add(id); b.classList.add('elegida'); }
                else { aviso('Máximo 8 sillas por reserva', true); }
                const elegidas = [...pantalla.querySelectorAll('.silla.elegida')];
                document.getElementById('elegidas').textContent = elegidas.length ? elegidas.map(e => e.dataset.etiqueta).join(', ') : 'Elige hasta 8 sillas';
                document.getElementById('total').textContent = pesos(elegidas.reduce((t, e) => t + Number(e.dataset.precio), 0));
                document.getElementById('btnReservar').disabled = !elegidas.length;
            });
            document.getElementById('btnReservar').onclick = () => reservar(m.funcion.id);
        } catch (e) {
            pantalla.innerHTML = `<p class="vacio">${esc(e.message)}</p>`;
        }
    }

    async function reservar(idFuncion) {
        const boton = document.getElementById('btnReservar');
        boton.disabled = true;
        try {
            const datos = await graphql(`
mutation Reservar($funcion: ID!, $sillas: [ID!]!) {
  reservarSillas(funcionId: $funcion, sillas: $sillas) {
    codigo estado canal total pelicula fecha hora sala sillas
  }
}`, { funcion: idFuncion, sillas: [...estado.elegidas] });
            const r = datos.reservarSillas;
            pantalla.innerHTML = `
                <div class="exito">
                    <i class="bi bi-check-circle-fill"></i>
                    <h1>¡Reserva creada!</h1>
                    <p class="codigo">${r.codigo}</p>
                    <p>${esc(r.pelicula)} · ${r.fecha} · ${hora12(r.hora)}<br>${esc(r.sala)} · sillas ${r.sillas.join(', ')}</p>
                    <p class="total-grande">${pesos(r.total)}</p>
                    <p class="pista">Estado ${r.estado} · canal ${r.canal}. Tus sillas quedan bloqueadas 10 minutos:
                        págala en «Mis reservas» de la web o en la taquilla con este código.</p>
                    <a class="primario" href="/reservas/mias">Pagar ahora</a>
                    <button class="secundario" id="btnOtra">Volver a la cartelera</button>
                </div>`;
            document.getElementById('btnOtra').onclick = verCartelera;
        } catch (e) {
            boton.disabled = false;
            if (e.tipo === 'UNAUTHORIZED') {
                aviso('Inicia sesión como Cliente para reservar', true);
                verCuenta();
            } else {
                aviso(e.message, true);
                verMapa(idFuncion);
            }
        }
    }

    // ---------------------------------------------------------------
    // Mis reservas
    // ---------------------------------------------------------------
    async function verReservas() {
        pantalla.innerHTML = '<div class="cargando">Cargando tus reservas…</div>';
        try {
            const datos = await graphql(`
query {
  misReservas { id codigo estado canal total pelicula fecha hora sala sillas }
}`);
            if (!datos.misReservas.length) {
                pantalla.innerHTML = '<p class="vacio"><i class="bi bi-ticket"></i><br>Todavía no tienes reservas.</p>';
                return;
            }
            pantalla.innerHTML = '<h1>Mis reservas</h1>' + datos.misReservas.map(r => `
                <article class="reserva ${r.estado.toLowerCase()}">
                    <div class="fila-top"><b>${esc(r.pelicula)}</b><span class="estado">${r.estado}</span></div>
                    <p class="meta">${r.fecha} · ${hora12(r.hora)} · ${esc(r.sala)} · ${r.canal}</p>
                    <p>Código <b>${r.codigo}</b> · sillas ${r.sillas.join(', ')} · ${pesos(r.total)}</p>
                    ${r.estado === 'PAGADA' || r.estado === 'PENDIENTE' ? `<button class="secundario cancelar" data-id="${r.id}">Cancelar</button>` : ''}
                </article>`).join('');
            pantalla.querySelectorAll('.cancelar').forEach(b => b.onclick = () => cancelar(b.dataset.id));
        } catch (e) {
            if (e.tipo === 'UNAUTHORIZED') { verCuenta(); aviso('Inicia sesión como Cliente para ver tus reservas', true); }
            else pantalla.innerHTML = `<p class="vacio">${esc(e.message)}</p>`;
        }
    }

    async function cancelar(id) {
        if (!confirm('¿Cancelar esta reserva? Las sillas quedarán libres.')) return;
        try {
            const datos = await graphql(`
mutation Cancelar($id: ID!) {
  cancelarReserva(reservaId: $id) { codigo estado }
}`, { id });
            aviso('Reserva ' + datos.cancelarReserva.codigo + ' ' + datos.cancelarReserva.estado.toLowerCase());
            verReservas();
        } catch (e) {
            aviso(e.message, true);
        }
    }

    // ---------------------------------------------------------------
    // Cuenta
    // ---------------------------------------------------------------
    function verCuenta() {
        pantalla.innerHTML = `
            <div class="exito">
                <i class="bi bi-person-circle"></i>
                <h1>Tu cuenta</h1>
                <p>La app usa la misma sesión de la web. Para reservar, inicia sesión como Cliente y vuelve aquí.</p>
                <a class="primario" href="/login">Iniciar sesión</a>
                <a class="secundario" href="/registro">Crear mi cuenta</a>
                <a class="secundario" href="/">Ir a la web</a>
            </div>`;
    }

    // ---------------------------------------------------------------
    document.querySelectorAll('.pestana').forEach(b => b.onclick = () => {
        document.querySelectorAll('.pestana').forEach(p => p.classList.toggle('activa', p === b));
        ({ cartelera: verCartelera, reservas: verReservas, cuenta: verCuenta })[b.dataset.vista]();
    });
    document.getElementById('btnVerApi').onclick = () => { document.getElementById('hojaApi').hidden = false; };
    document.getElementById('cerrarApi').onclick = () => { document.getElementById('hojaApi').hidden = true; };
    verCartelera();
})();
