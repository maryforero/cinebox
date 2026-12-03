// HU-09 / HU-12: selección de sillas en el mapa, total en vivo y cambio en efectivo.
// Las reglas reales (máximo de sillas, sillas ocupadas, precios) se validan en ReservaService.
(function () {
    const MAXIMO = 8;
    const casillas = Array.from(document.querySelectorAll('input[name="sillas"]'));
    const texto = document.getElementById('sillasElegidas');
    const total = document.getElementById('total');
    const aviso = document.getElementById('avisoMaximo');
    const boton = document.getElementById('btnConfirmar');
    const medio = document.getElementById('medio');
    const recibido = document.getElementById('recibido');
    const cambio = document.getElementById('cambio');
    const bloqueEfectivo = document.getElementById('bloqueEfectivo');
    const pesos = n => n.toLocaleString('es-CO', { maximumFractionDigits: 0 });

    function actualizar() {
        const elegidas = casillas.filter(c => c.checked);
        const suma = elegidas.reduce((t, c) => t + Number(c.dataset.precio), 0);
        texto.textContent = elegidas.length ? elegidas.map(c => c.dataset.etiqueta).join(', ') : 'ninguna';
        total.textContent = pesos(suma);
        aviso.classList.toggle('text-danger', elegidas.length >= MAXIMO);
        casillas.forEach(c => { if (!c.checked && c.dataset.ocupada !== 'si') c.disabled = c.hasAttribute('data-bloqueada') || elegidas.length >= MAXIMO; });
        let listo = elegidas.length > 0;
        if (medio) {
            const efectivo = medio.value === 'EFECTIVO';
            bloqueEfectivo.style.display = efectivo ? '' : 'none';
            const dado = Number(recibido.value || 0);
            cambio.textContent = pesos(Math.max(0, dado - suma));
            if (efectivo) listo = listo && dado >= suma;
        }
        boton.disabled = !listo;
    }

    // Las sillas ocupadas llegan deshabilitadas desde el servidor y no se vuelven a habilitar
    casillas.forEach(c => { if (c.disabled) c.setAttribute('data-bloqueada', ''); });
    casillas.forEach(c => c.addEventListener('change', actualizar));
    if (medio) {
        medio.addEventListener('change', actualizar);
        recibido.addEventListener('input', actualizar);
    }
    document.getElementById('formSillas').addEventListener('submit', () => { boton.disabled = true; });
    actualizar();
})();
