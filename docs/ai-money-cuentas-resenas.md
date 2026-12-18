# AI Money — cuentas financieras: qué dicen los usuarios y qué tomar para Finia

Fecha: 2026-12-17. Investigación *clean room*: solo ideas y patrones, nada de textos, íconos ni diseño copiados.

## 1. Lo que hay en la red (poco)

- **Reseñas públicas casi inexistentes.** App Store: 4.8/5 con solo 9 calificaciones y 2 reseñas con texto, ambas positivas y genéricas ("muy fácil de usar, te ahorra tiempo con las automatizaciones"). La ficha de Google Play no se pudo leer (se carga con JavaScript). No hay hilos en Reddit ni foros sobre la app.
- **Las notas de versión sí dicen mucho**: muestran qué le pedían los usuarios y qué tuvieron que corregir:
  - Tarjetas que "cuadran al centavo" con el estado de cuenta: interés capturable, cuota de manejo, seguro, pago mínimo real (5.4, 6.2).
  - Avisar cuando un estado de cuenta está vencido y dejar de pedirlo una vez pagado (5.1, 5.4). Pagar antes ya no lo marca como vencido (4.4).
  - Compras a meses con fórmula de cuotas e interés sobre lo que se debe (4.4, 6.2).
  - Elegir si una compra cuenta en la fecha de compra o en la fecha de pago de la tarjeta (4.4).
  - Patrimonio = activos − deudas (5.4).
  - Transferencias muestran el apodo de la cuenta; la comisión se guarda como gasto (6.0.x).
  - Elegir banco ya no cambiaba la moneda por error (6.0.7). "Modo clásico" sin cuentas para quien no las quiere (6.2).
- **Quejas generales del mercado (otras apps de presupuesto):** la sincronización bancaria que falla es la queja número uno, junto con fechas de corte o pago equivocadas y funciones básicas detrás de un pago.

## 2. Cruce con las capturas (recorrido de 52, 25 de cuentas)

| AI Money (capturas) | Respaldo en notas/reseñas | Finia hoy (`Account.kt`) |
|---|---|---|
| Primero se elige el tipo (débito/crédito/efectivo) con tarjetas pastel | Facilidad = lo único que elogian | 4 tipos (incluye Ahorro aparte) |
| Solo el banco es obligatorio; avanzado plegado | — | Formulario más largo en una sola vista |
| Crédito: cupo, corte, pago, deuda actual | Gran parte de las notas van sobre esto | Tiene `limite`, `corte`, `pago`, `deudaTarjeta` como texto/número sueltos |
| Efectivo: "¿dinero nuevo o viene de otra cuenta?" | Evita duplicar el patrimonio | No se pregunta |

## 3. Ideas priorizadas para Finia (manteniendo el estilo claro y verde)

**Alta (poco esfuerzo, mucho valor)**
1. **Formulario en dos pasos y mínimo obligatorio**: elegir tipo con 4 tarjetas grandes en verdes suaves y luego solo nombre + saldo; banco, red, dígitos y color en un bloque plegable "Más detalles".
2. **Fechas de corte y pago como día del mes** (selector 1–31) en vez de texto libre, con vista previa: "Próximo corte: 5 ene · Pagar antes del 25 ene".
3. **Saldo inicial del efectivo con origen**: "¿Es dinero nuevo o lo sacaste de otra cuenta?" → si viene de otra, se crea una transferencia y no infla el total.
4. **Barra de uso del cupo** en el detalle de crédito (deuda / límite) con verde → ámbar → rojo, y el número exacto debajo.

**Media**
5. **Aviso de pago próximo y vencido** que desaparece en cuanto se registra el pago (ya existe `CardPaymentSheet`: conectarlo).
6. **Patrimonio neto** en el resumen: activos − deudas de tarjetas, con su desglose al tocar.
7. **Edición sin miedo**: cambiar banco o tipo no debe alterar saldo ni moneda; si un cambio afecta números, mostrar "esto ajusta tu saldo en X" antes de guardar.
8. **Unir Ahorro dentro de Débito** con una casilla "es de ahorro", para reducir opciones como hace AI Money (decisión de Alex).

**Baja / más adelante**
9. Compras a meses con cuotas e interés; captura opcional del interés del estado de cuenta.
10. Elegir si una compra a crédito cuenta en la fecha de compra o en la de pago.
11. Comisiones de transferencia guardadas como gasto automático.

## Fuentes
- [AI Money: Control de Gastos — App Store](https://apps.apple.com/us/app/ai-money-control-de-gastos/id6758800824?l=es-MX) (calificación, reseñas y notas de versión)
- [Sitio oficial AI Money](https://www.ai-money.app/) y [su comparativa 2026](https://www.ai-money.app/blog/best-budgeting-apps-2026/) (de la propia empresa)
- [Unstar: apps de presupuesto según reseñas de 1–3 estrellas, 2026](https://unstar.app/blog/ynab-rocket-money-monarch-everydollar-copilot-budget-apps-ranked-2026)
- [Gerald: desventajas de las apps que rastrean fechas de pago](https://joingerald.com/learn/debt--credit/drawbacks-of-debt-tracking-apps-for-payment-dates)
- [NerdWallet: mejores apps de presupuesto 2026](https://nerdwallet.com/finance/learn/best-budget-apps)
- Ficha de Google Play `com.cuentate.aimoney`: no se pudo leer.
