// HU-06 (REQ-06.2): dibuja el mapa de sillas mientras el Administrador escribe filas y columnas.
// Solo es una vista previa: las sillas reales las genera SalaService al guardar.
(function () {
    const filas = document.getElementById('filas');
    const columnas = document.getElementById('columnas');
    const preferenciales = document.getElementById('filasPreferenciales');
    const destino = document.getElementById('vistaPrevia');
    const total = document.getElementById('totalSillas');

    function entero(input, min, max) {
        const v = parseInt(input.value, 10);
        return Number.isNaN(v) ? 0 : Math.min(Math.max(v, min), max);
    }

    function dibujar() {
        const f = entero(filas, 0, 15);
        const c = entero(columnas, 0, 20);
        const p = entero(preferenciales, 0, 5);
        destino.replaceChildren();
        for (let i = 0; i < f; i++) {
            const letra = String.fromCharCode(65 + i);
            const fila = document.createElement('div');
            fila.className = 'mapa-fila';
            fila.append(etiqueta(letra));
            for (let n = 1; n <= c; n++) {
                const silla = document.createElement('span');
                silla.className = 'silla ' + (i >= f - p ? 'silla-preferencial' : 'silla-general');
                silla.textContent = n;
                fila.append(silla);
            }
            fila.append(etiqueta(letra));
            destino.append(fila);
        }
        total.textContent = f * c;
    }

    function etiqueta(texto) {
        const s = document.createElement('span');
        s.className = 'mapa-letra';
        s.textContent = texto;
        return s;
    }

    [filas, columnas, preferenciales].forEach(el => el.addEventListener('input', dibujar));
    dibujar();
})();
