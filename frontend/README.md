# Frontend (React + TypeScript)

See the [main README](../README.md) for how to run the whole app.

```bash
npm ci
npm run dev     # http://localhost:5173, forwards /api to the backend on :8080
npm run build   # strict type check + production build into dist/
npm run lint    # oxlint
```

- `src/api/`: typed API client. `http.ts` handles CSRF, errors and session expiry. `types.ts` mirrors the backend DTOs.
- `src/auth/`: who is signed in (always asked from the backend) and route guards.
- `src/pages/`: one component per screen.
- No `any` types; TypeScript runs in strict mode.
