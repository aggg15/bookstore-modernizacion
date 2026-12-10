# Frontend de BookStore

Next.js 16 + TypeScript + Tailwind CSS 4, con Node.js 24 LTS. Habla con el backend solo por la API
REST (`src/lib/api.ts`): en el servidor usa `API_URL`; en el navegador, rutas relativas `/api` que
el proxy envía al backend.

```sh
npm ci
npm run dev          # http://localhost:3000
npm run typecheck    # tipos (genera antes los tipos de las rutas)
npm run lint
npm test             # Vitest
npm run e2e          # Playwright: axe y anchos de 375, 768 y 1280 px
```

Las pruebas que verifican una regla llevan su `RULE-xxx` en el nombre (constitución III).
Los importes llegan del backend como cadenas decimales y solo se formatean (`src/lib/formato.ts`).
