# Inspiración de UI para Finia (dic 2026)

Investigación hecha sin copiar: aquí solo hay principios e ideas propias. No se reproduce el diseño de ninguna app.

## Mejores fuentes
- Material 3 / M3 Expressive: https://m3.material.io (color, tipografía, formas, movimiento)
- Contraste accesible (codelab de Google): https://codelabs.developers.google.com/color-contrast-accessibility
- Tamaño de los objetivos táctiles en Android: https://support.google.com/accessibility/android/answer/7101858
- Guías de UX fintech 2026: https://eleken.co/blog-posts/fintech-ux-best-practices · https://lollypop.design/blog/2026/june/banking-app-ui-design/ · https://www.mindtheproduct.com/ux-that-builds-trust-what-top-fintechs-get-right/
- Inspiración (solo para mirar flujos): Mobbin (mobbin.com) y Capturando.la (en español)
- Trabajar con IA: https://www.thealien.design/insights/fintech-ux-design-trends. Advierte que los layouts genéricos hechos con IA suelen olvidar los indicadores de paso y las señales de confianza.

## Reglas base
- Texto normal con contraste de 4.5:1 o más; texto grande e íconos, 3:1 o más (WCAG AA).
- Objetivos táctiles de 48×48 dp como mínimo, separados al menos 8 dp.
- Espaciado en una retícula de 4/8 dp, una sola acción principal por pantalla y jerarquía tipográfica de 3 niveles como máximo (saldo, título y detalle).

## Hallazgos en el código actual (core/theme/Color.kt)
- `TextSecondary` #8A8D84 sobre `ScreenBg` #FAF9F6 da unos 3.3:1. **No cumple** para texto normal. Propuesta: oscurecerlo a ~#6B6F66, o usar `TextMuted` #5F6359 (~6:1).
- `TextFaint` #B0AEA8 da unos 2.1:1. Usarlo solo en elementos decorativos, nunca en texto que haya que leer.
- `Accent` #1B6C4B sobre blanco da unos 6:1. Sirve para botones y montos.

## Ideas concretas para Finia (manteniendo el estilo claro y verde)
1. **Inicio:** el saldo total en tipografía grande (display) arriba y, justo debajo, una línea de contexto ("+$1,200 este mes" en verde, o en rojo `Danger` si es negativo, siempre con signo y no solo con color).
2. **Tarjetas de cuenta:** un chip con el tipo de cuenta (Débito, Crédito o Efectivo) en `AccentSoft` y el monto alineado a la derecha con números tabulares (`fontFeatureSettings = "tnum"`) para que las cifras queden en columna.
3. **Hoja "Nueva cuenta":** primero se elige el tipo y después aparecen solo los campos de ese tipo. Mostrar un indicador de paso (1/2), validar mientras se escribe y dejar los campos avanzados plegados.
4. **Revisión de notificaciones bancarias:** tarjetas con origen, monto y categoría sugerida, y dos acciones grandes (Confirmar / Editar) de 48 dp. Para descartar, deslizar con opción de deshacer.
5. **Confianza:** microtextos que expliquen qué se guarda y dónde ("Se guarda en tu cuenta, solo tú lo ves"), y estados vacíos con una ilustración simple y una sola acción.
6. **Formas y movimiento (M3 Expressive):** esquinas de 16–24 dp en las hojas y tarjetas, y una transición de contenedor al abrir una cuenta. Animaciones breves (200–300 ms) que respeten el ajuste de "reducir movimiento".
7. **Accesibilidad:** `contentDescription` en los íconos, montos leídos completos por TalkBack ("menos mil doscientos pesos") y pruebas con letra al 200 %.
8. **IA en el proceso:** usar la IA para generar variantes y criticarlas contra estas reglas (contraste, 48 dp, una acción principal), no para aceptar layouts tal como salen.
